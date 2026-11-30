package icu.freefeng.singleentry

import android.app.Application
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import icu.freefeng.singleentry.data.AppPreferences
import icu.freefeng.singleentry.data.BillImportManager
import icu.freefeng.singleentry.data.BillImportPreview
import icu.freefeng.singleentry.data.ClipboardExpenseParser
import icu.freefeng.singleentry.data.ClipboardExpenseSuggestion
import icu.freefeng.singleentry.data.DataTransferManager
import icu.freefeng.singleentry.data.DailyReminderManager
import icu.freefeng.singleentry.data.EntryClassifier
import icu.freefeng.singleentry.data.EntryDuplicateDetector
import icu.freefeng.singleentry.data.EntryRuleMemory
import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.tagRecognitionChangeDetail
import icu.freefeng.singleentry.data.ExcelBillManager
import icu.freefeng.singleentry.data.ExportedDocument
import icu.freefeng.singleentry.data.LedgerDatabase
import icu.freefeng.singleentry.data.LedgerEntry
import icu.freefeng.singleentry.data.MarkdownBillManager
import icu.freefeng.singleentry.data.Place
import icu.freefeng.singleentry.data.PlaceCatalog
import icu.freefeng.singleentry.data.PlaceCloudCatalogManager
import icu.freefeng.singleentry.data.CatalogPlace
import icu.freefeng.singleentry.data.PlaceKind
import icu.freefeng.singleentry.data.PlaceRecognizer
import icu.freefeng.singleentry.data.PdfReportGenerator
import icu.freefeng.singleentry.data.PreferencesStore
import icu.freefeng.singleentry.data.RecycleBinEntry
import icu.freefeng.singleentry.data.SharedBillManager
import icu.freefeng.singleentry.data.SharedBillRecord
import icu.freefeng.singleentry.data.TextBillManager
import icu.freefeng.singleentry.data.ProblemIssueDraft
import icu.freefeng.singleentry.data.TagCorrectionJournal
import icu.freefeng.singleentry.data.TagCorrectionRecord
import icu.freefeng.singleentry.data.UserCloudSubmissionManager
import icu.freefeng.singleentry.data.categoryOf
import icu.freefeng.singleentry.data.incomeSourceOf
import icu.freefeng.singleentry.data.canonicalMultiExpenseCategory
import icu.freefeng.singleentry.data.classifyMultiExpense
import icu.freefeng.singleentry.data.classifyMultiExpenseForPlace
import icu.freefeng.singleentry.data.classifyMultiExpenseLeaves
import icu.freefeng.singleentry.data.isMultiExpenseCategory
import icu.freefeng.singleentry.data.singleCategoryToMultiExpense
import icu.freefeng.singleentry.data.multiExpenseGroupCategory
import icu.freefeng.singleentry.data.canonicalPlaceKey
import icu.freefeng.singleentry.update.UpdateChecker
import icu.freefeng.singleentry.update.UpdateInfo
import icu.freefeng.singleentry.update.unreadReleaseHighlights
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.yield
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object Latest : UpdateState
    data class Available(val info: UpdateInfo) : UpdateState
    data class Error(val message: String) : UpdateState
}

sealed interface DataTransferState {
    data object Idle : DataTransferState
    data class Working(val message: String) : DataTransferState
    data class Success(
        val message: String,
        val document: ExportedDocument? = null,
        val title: String = "完成"
    ) : DataTransferState
    data class Error(val message: String) : DataTransferState
}

sealed interface BillImportState {
    data object Idle : BillImportState
    data object Working : BillImportState
    data class Preview(val data: BillImportPreview) : BillImportState
    data class Error(val message: String) : BillImportState
}

sealed interface SharedBillState {
    data object Idle : SharedBillState
    data class Working(val message: String) : SharedBillState
    data class Success(val message: String) : SharedBillState
    data class Error(val message: String) : SharedBillState
}

sealed interface ProblemUploadState {
    data object Idle : ProblemUploadState
    data object Uploading : ProblemUploadState
    data class Success(val message: String) : ProblemUploadState
    data class Error(val message: String) : ProblemUploadState
}

enum class MoreFeatureAction { RECOGNIZE_TAGS, RECOGNIZE_PLACES, SYNC_TAGS, SYNC_PLACES, UPLOAD_LOGS }

data class MoreFeaturePreviewItem(
    val key: String,
    val title: String,
    val detail: String
)

sealed interface MoreFeatureState {
    data object Idle : MoreFeatureState
    data class Preview(val action: MoreFeatureAction, val items: List<MoreFeaturePreviewItem>) : MoreFeatureState
    data class Running(val action: MoreFeatureAction, val current: Int, val total: Int) : MoreFeatureState
    data class Success(val message: String, val action: MoreFeatureAction? = null) : MoreFeatureState
    data class Error(val message: String, val action: MoreFeatureAction? = null) : MoreFeatureState
}

private const val ENTRY_CATEGORY_MIGRATION_VERSION = 1
private const val MULTI_EXPENSE_AUDIT_VERSION = 1

internal fun buildExpenseTagSyncUpdates(
    sourceEntries: List<LedgerEntry>,
    multiLevelEnabled: Boolean,
    multiTagSelectionEnabled: Boolean,
    isManual: (Long) -> Boolean,
    singleRule: (String) -> String?,
    multiRule: (String) -> List<String>
): List<LedgerEntry> = sourceEntries.asSequence()
    .filter { it.type == EntryType.EXPENSE && !isManual(it.id) }
    .mapNotNull { entry ->
        if (multiLevelEnabled) {
            val learned = multiRule(entry.title)
                .filter(::isMultiExpenseCategory)
                .ifEmpty { listOfNotNull(singleRule(entry.title)?.takeIf(::isMultiExpenseCategory)) }
                .distinct()
                .let { if (multiTagSelectionEnabled) it else it.take(1) }
            val primary = learned.firstOrNull() ?: return@mapNotNull null
            val current = entry.activeMultiExpenseCategories()
            entry.takeIf {
                entry.category != primary || entry.multiLevelCategory != primary || current != learned
            }?.copy(
                category = primary,
                multiLevelCategory = primary,
                multiLevelCategories = learned
            )
        } else {
            val learned = singleRule(entry.title)
                ?.takeUnless(::isMultiExpenseCategory)
                ?.takeIf(String::isNotBlank)
                ?: return@mapNotNull null
            entry.takeIf {
                entry.category != learned || entry.singleLevelCategory != learned
            }?.copy(category = learned, singleLevelCategory = learned)
        }
    }
    .toList()

private fun LedgerEntry.activeMultiExpenseCategories(): List<String> {
    val stored = multiLevelCategories.filter(::isMultiExpenseCategory).distinct()
    if (stored.isNotEmpty()) return stored
    return listOfNotNull(
        multiLevelCategory?.takeIf(::isMultiExpenseCategory)
            ?: category.takeIf(::isMultiExpenseCategory)
    )
}

private fun LedgerEntry.activeCategoryLabels(multiLevelEnabled: Boolean): String {
    val values = if (multiLevelEnabled) activeMultiExpenseCategories() else listOf(category)
    return values.distinct().joinToString("、") { categoryOf(it).label }
}

class LedgerViewModel(application: Application) : AndroidViewModel(application) {
    private val database = LedgerDatabase(application)
    private val preferencesStore = PreferencesStore(application)
    private val entryRuleMemory = EntryRuleMemory(application)
    private val tagCorrectionJournal = TagCorrectionJournal(application)

    /** Repairs only the two confirmed historical conflicts reported from a real device. */
    private fun repairKnownMultiExpenseMisclassifications() {
        database.allEntries().asSequence()
            .filter { it.type == EntryType.EXPENSE }
            .mapNotNull { entry ->
                val text = "${entry.title} ${entry.note}"
                val corrected = when {
                    text.contains("烤冷面", ignoreCase = true) &&
                        entry.category != "multi:meals:烤冷面" ->
                        "multi:meals:烤冷面"
                    text.contains("讲义", ignoreCase = true) &&
                        entry.category != "multi:study:教辅" ->
                        "multi:study:教辅"
                    else -> null
                }
                corrected?.takeIf { it != entry.category }?.let {
                    entry.copy(category = it, multiLevelCategory = it, multiLevelCategories = listOf(it))
                }
            }
            .forEach(database::saveEntry)
    }

    private fun migrateRemovedMultiExpenseCategories() {
        fun replacement(category: String): String = when (category) {
            "multi:meals:烤串" -> "multi:meals:烧烤"
            "multi:groceries:手抓饼" -> "multi:meals:手抓饼"
            "multi:entertainment:网游" -> "multi:entertainment:端游"
            "multi:entertainment:刮刮乐" -> "multi:entertainment:彩票"
            "multi:entertainment:游戏皮肤" -> "multi:entertainment:其他娱乐"
            "multi:entertainment:月卡", "multi:entertainment:季卡" ->
                "multi:subscriptions:游戏月卡"
            "multi:study:自动铅" -> "multi:study:铅笔"
            "multi:study:A4打印纸" -> "multi:study:打印复印"
            "multi:home_daily:棉柔巾" -> "multi:home_daily:湿巾"
            "multi:pets:寄养" -> "multi:pets:宠物"
            "multi:groceries:保鲜膜", "multi:groceries:保鲜袋" ->
                "multi:groceries:保鲜"
            "multi:groceries:芝麻香油" -> "multi:groceries:香油"
            "multi:subscriptions:工具订阅" -> "multi:subscriptions:软件买断"
            "multi:subscriptions:笔记会员" -> "multi:subscriptions:软件订阅"
            else -> canonicalMultiExpenseCategory(category)
        }
        database.allEntries().asSequence()
            .filter { it.type == EntryType.EXPENSE }
            .mapNotNull { entry ->
                val primary = replacement(entry.category)
                val remembered = entry.multiLevelCategory?.let(::replacement)
                val categories = entry.multiLevelCategories.map(::replacement).distinct()
                entry.copy(
                    category = primary,
                    multiLevelCategory = remembered,
                    multiLevelCategories = categories
                ).takeIf { it != entry }
            }
            .forEach(database::saveEntry)
    }

    /**
     * One-time, high-confidence audit requested for March through July 2026.
     * It uses explicit product terms and known place kinds only; ambiguous free text
     * is deliberately left untouched so manual labels are never guessed over.
     */
    private fun auditHistoricalMultiExpenseCategories() {
        val start = LocalDate.of(2026, 3, 1)
        val end = LocalDate.of(2026, 7, 31)
        val zone = ZoneId.systemDefault()
        val prefs = preferencesStore.load()
        val knownPlaces = database.allPlaces()
        var scanned = 0
        var changed = 0
        database.allEntries().asSequence()
            .filter { it.type == EntryType.EXPENSE }
            .filter { entry ->
                val date = Instant.ofEpochMilli(entry.timestamp).atZone(zone).toLocalDate()
                !date.isBefore(start) && !date.isAfter(end)
            }
            .forEach { entry ->
                scanned++
                val placeKind = knownPlaces.firstOrNull { place ->
                    place.id == entry.placeId ||
                        (!entry.placeName.isNullOrBlank() &&
                            (place.name.equals(entry.placeName, ignoreCase = true) ||
                                place.aliases.any { it.equals(entry.placeName, ignoreCase = true) }))
                }?.kind ?: PlaceRecognizer.recognize(entry.title, knownPlaces)?.kind
                val text = "${entry.title} ${entry.note}"
                val leaves = classifyMultiExpenseLeaves(text)
                val primary = leaves.firstOrNull() ?: classifyMultiExpenseForPlace(text, placeKind)
                    ?: return@forEach
                val categories = if (prefs.multiTagSelectionEnabled && leaves.isNotEmpty()) {
                    leaves
                } else {
                    listOf(primary)
                }
                val corrected = entry.copy(
                    category = primary,
                    multiLevelCategory = primary,
                    multiLevelCategories = categories
                )
                if (corrected != entry) {
                    database.saveEntry(corrected)
                    changed++
                }
            }
        Log.i("LedgerAudit", "multi-tag audit 2026-03..07 scanned=$scanned changed=$changed")
    }

    // Show Compose immediately. SQLite loading and one-time migrations run on
    // IO so a large ledger can never hold the activity on a white first frame.
    var entries by mutableStateOf<List<LedgerEntry>>(emptyList())
        private set
    var places by mutableStateOf<List<Place>>(emptyList())
        private set
    var recycleBinEntries by mutableStateOf<List<RecycleBinEntry>>(emptyList())
        private set
    var preferences by mutableStateOf(preferencesStore.load())
        private set
    var updateState by mutableStateOf<UpdateState>(UpdateState.Idle)
        private set
    internal var releaseHighlights by mutableStateOf(
        unreadReleaseHighlights(BuildConfig.VERSION_NAME, preferencesStore.acknowledgedReleaseVersion())
    )
        private set
    var dataTransferState by mutableStateOf<DataTransferState>(DataTransferState.Idle)
        private set
    var billImportState by mutableStateOf<BillImportState>(BillImportState.Idle)
        private set
    var sharedBillState by mutableStateOf<SharedBillState>(SharedBillState.Idle)
        private set
    var sharedBillRecords by mutableStateOf(SharedBillManager.loadRecords(application))
        private set
    var clipboardSuggestions by mutableStateOf<List<ClipboardExpenseSuggestion>>(emptyList())
        private set
    var moreFeatureState by mutableStateOf<MoreFeatureState>(MoreFeatureState.Idle)
        private set
    var problemUploadState by mutableStateOf<ProblemUploadState>(ProblemUploadState.Idle)
        private set

    private var pendingMoreFeatureEntries: List<LedgerEntry> = emptyList()
    private var pendingMoreFeaturePlaces: List<Place> = emptyList()
    private var pendingCloudPlaceKeys: Set<String> = emptySet()
    private var pendingCorrectionRecords: List<TagCorrectionRecord> = emptyList()
    private var moreFeatureJob: Job? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            // Render persisted entries as the very first database operation. The
            // migrations below can be expensive on a long-running ledger; making
            // the UI wait caused a misleading empty-today state on every cold start.
            val initialEntries = database.allEntries()
            withContext(Dispatchers.Main) {
                entries = initialEntries
            }
            // The catalog and historical migrations are maintenance, not launch
            // prerequisites. Let the first navigation gesture and its animation
            // complete before starting their CPU work on a background-priority
            // thread. This is especially important on devices with one or two
            // performance cores.
            delay(2_500)
            val originalThreadPriority = android.os.Process.getThreadPriority(android.os.Process.myTid())
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND)
            val maintenanceState = try {
            database.migratePlaceKind(
                names = PlaceCatalog.entries.filter { it.kind == PlaceKind.TEA_DRINK }.map { it.name },
                from = PlaceKind.RESTAURANT,
                to = PlaceKind.TEA_DRINK
            )
            database.migrateLegacyEntryCategories()
            repairKnownMultiExpenseMisclassifications()
            migrateRemovedMultiExpenseCategories()
            if (preferencesStore.needsEntryCategoryMigration(ENTRY_CATEGORY_MIGRATION_VERSION)) {
                database.reclassifyRecognizedExpenseCategories()
                preferencesStore.markEntryCategoryMigration(ENTRY_CATEGORY_MIGRATION_VERSION)
            }
            if (preferences.multiLevelExpenseEnabled &&
                preferencesStore.needsMultiExpenseAudit(MULTI_EXPENSE_AUDIT_VERSION)
            ) {
                auditHistoricalMultiExpenseCategories()
                preferencesStore.markMultiExpenseAudit(MULTI_EXPENSE_AUDIT_VERSION)
            }

            val loadedEntries = database.allEntries()
            val loadedPlaces = database.allPlaces()
            val loadedRecycleBin = database.allRecycleBinEntries()
            // Preserve corrections made before provenance tracking was introduced.
            val newlyRecognizableCategories = setOf("haircut", "lottery", "vpn", "shower", "laundry")
            // Migrate genuine multi-level edits that older builds stored in the shared
            // manual set. A remembered multi rule is the provenance evidence; entries
            // without one were the false positives created by the old classifier audit.
            loadedEntries.asSequence()
                .filter {
                    it.type == EntryType.EXPENSE &&
                        isMultiExpenseCategory(it.category) &&
                        entryRuleMemory.isManualCategory(it.id)
                }
                .filter {
                    entryRuleMemory.multiExpenseCategories(it.title).isNotEmpty() ||
                        entryRuleMemory.expenseCategory(it.title)?.let(::isMultiExpenseCategory) == true
                }
                .forEach { entryRuleMemory.markManualMultiCategory(it.id) }
            // Older builds compared multi-level ids with the single-level classifier and
            // permanently marked virtually every multi-level entry as manual. Remove only
            // those false positives that have no remembered single-level correction.
            entryRuleMemory.unmarkManualCategories(loadedEntries.asSequence()
                .filter { it.type == EntryType.EXPENSE && isMultiExpenseCategory(it.category) }
                .filter {
                    val detectedSingle = EntryClassifier.classifyExpense("${it.title} ${it.note}")
                    val rememberedSingle = entryRuleMemory.expenseCategory(it.title)
                        ?.takeUnless(::isMultiExpenseCategory)
                    val storedSingle = it.singleLevelCategory?.takeUnless(::isMultiExpenseCategory)
                    (rememberedSingle.isNullOrBlank() || rememberedSingle == detectedSingle) &&
                        (storedSingle.isNullOrBlank() || storedSingle == detectedSingle)
                }
                .map { it.id }
                .toList())
            entryRuleMemory.markManualCategories(loadedEntries.asSequence()
                .filter {
                    it.type == EntryType.EXPENSE &&
                        it.category !in setOf("other", "food") &&
                        !isMultiExpenseCategory(it.category)
                }
                .filter {
                    val detected = EntryClassifier.classifyExpense("${it.title} ${it.note}")
                    detected != it.category && detected !in newlyRecognizableCategories
                }
                .map { it.id }
                .toList())
            Triple(loadedEntries, loadedPlaces, loadedRecycleBin)
            } finally {
                android.os.Process.setThreadPriority(originalThreadPriority)
            }
            val (loadedEntries, loadedPlaces, loadedRecycleBin) = maintenanceState
            withContext(Dispatchers.Main) {
                entries = loadedEntries
                places = loadedPlaces
                recycleBinEntries = loadedRecycleBin
                PlaceCatalog.mergeCustom(loadedPlaces.map { CatalogPlace(it.name, it.kind, "用户添加") })
            }
        }
        viewModelScope.launch {
            delay(5_000)
            val cloudPlaces = withContext(Dispatchers.IO) { PlaceCloudCatalogManager.fetch() }
            cloudPlaces.onSuccess(PlaceCatalog::mergeCustom)
        }
    }

    fun saveEntry(entry: LedgerEntry): Long {
        val previous = entries.firstOrNull { it.id == entry.id && entry.id != 0L }
        if (previous != null && previous.type == entry.type) {
            when (entry.type) {
                EntryType.EXPENSE -> {
                    val nextMulti = entry.activeMultiExpenseCategories()
                    val previousMulti = previous.activeMultiExpenseCategories()
                    val nextSingle = entry.category.takeUnless(::isMultiExpenseCategory)
                        ?: entry.singleLevelCategory?.takeUnless(::isMultiExpenseCategory)
                    val previousSingle = previous.category.takeUnless(::isMultiExpenseCategory)
                        ?: previous.singleLevelCategory?.takeUnless(::isMultiExpenseCategory)
                    val multiChanged = nextMulti.isNotEmpty() && nextMulti != previousMulti
                    val singleChanged = !nextSingle.isNullOrBlank() && nextSingle != previousSingle
                    if (multiChanged) {
                        entryRuleMemory.rememberMultiExpense(entry.title, nextMulti)
                        entryRuleMemory.markManualMultiCategory(entry.id)
                        tagCorrectionJournal.append(
                            entryType = entry.type,
                            title = entry.title,
                            note = entry.note,
                            beforeCategories = previousMulti,
                            afterCategories = nextMulti,
                            multiLevelEnabled = true
                        )
                    }
                    if (singleChanged) {
                        entryRuleMemory.rememberExpense(entry.title, nextSingle)
                        entryRuleMemory.markManualCategory(entry.id)
                        tagCorrectionJournal.append(
                            entryType = entry.type,
                            title = entry.title,
                            note = entry.note,
                            beforeCategories = listOfNotNull(previousSingle),
                            afterCategories = listOf(nextSingle),
                            multiLevelEnabled = false
                        )
                    }
                }
                EntryType.INCOME -> entry.incomeSource?.takeIf {
                    it.isNotBlank() && it != previous.incomeSource
                }?.let {
                    entryRuleMemory.rememberIncome(entry.title, it)
                    tagCorrectionJournal.append(
                        entryType = entry.type,
                        title = entry.title,
                        note = entry.note,
                        beforeCategories = listOfNotNull(previous.incomeSource),
                        afterCategories = listOf(it),
                        multiLevelEnabled = false
                    )
                }
                EntryType.NOTE -> Unit
            }
            if (entry.placeName != previous.placeName || entry.placeId != previous.placeId) {
                entryRuleMemory.markManualPlace(entry.id)
            }
        }
        val uniqueEntry = if (entry.type == EntryType.NOTE && entry.id == 0L) {
            entries.firstOrNull { it.type == EntryType.NOTE && icu.freefeng.singleentry.ui.isSameDay(it.timestamp, entry.timestamp) }
                ?.let { entry.copy(id = it.id) } ?: entry
        } else entry
        val classified = if (uniqueEntry.id == 0L) {
            when (uniqueEntry.type) {
                EntryType.EXPENSE -> {
                    val recognizedPlace = if (uniqueEntry.placeName.isNullOrBlank()) {
                        PlaceRecognizer.recognize(uniqueEntry.title, places)
                    } else null
                    val selectedKind = recognizedPlace?.kind ?: places.firstOrNull { place ->
                        place.id == uniqueEntry.placeId ||
                            (!uniqueEntry.placeName.isNullOrBlank() && place.name == uniqueEntry.placeName)
                    }?.kind
                    val rememberedMulti = if (preferences.multiLevelExpenseEnabled) {
                        entryRuleMemory.multiExpenseCategories(uniqueEntry.title)
                            .filter(::isMultiExpenseCategory)
                            .ifEmpty {
                                listOfNotNull(
                                    entryRuleMemory.expenseCategory(uniqueEntry.title)
                                        ?.takeIf(::isMultiExpenseCategory)
                                )
                            }
                    } else emptyList()
                    val remembered = if (preferences.multiLevelExpenseEnabled) {
                        rememberedMulti.firstOrNull()
                    } else {
                        entryRuleMemory.expenseCategory(uniqueEntry.title)
                            ?.takeUnless(::isMultiExpenseCategory)
                    }
                    val recognizedMulti = if (preferences.multiLevelExpenseEnabled && rememberedMulti.isEmpty()) {
                        automaticMultiCategories(uniqueEntry, selectedKind)
                    } else emptyList()
                    val category = remembered
                        ?: recognizedMulti.firstOrNull()
                        ?: defaultCategoryForPlace(selectedKind, uniqueEntry)
                        ?: automaticCategory(uniqueEntry)
                    uniqueEntry.copy(
                        category = category,
                        multiLevelCategories = when {
                            !preferences.multiLevelExpenseEnabled -> uniqueEntry.multiLevelCategories
                            rememberedMulti.isNotEmpty() -> if (preferences.multiTagSelectionEnabled) rememberedMulti else rememberedMulti.take(1)
                            recognizedMulti.isNotEmpty() -> recognizedMulti
                            else -> listOf(category)
                        },
                        placeId = recognizedPlace?.id ?: uniqueEntry.placeId,
                        placeName = recognizedPlace?.name ?: uniqueEntry.placeName
                    )
                }
                EntryType.INCOME -> uniqueEntry.copy(
                    category = "income",
                    incomeSource = uniqueEntry.incomeSource
                        ?: entryRuleMemory.incomeSource(uniqueEntry.title)
                        ?: EntryClassifier.classifyIncome(uniqueEntry.title)
                )
                EntryType.NOTE -> uniqueEntry.copy(amountCents = 0, category = "note", incomeSource = null, placeId = null, placeName = null)
            }
        } else if (
            uniqueEntry.type == EntryType.EXPENSE &&
            previous != null &&
            (uniqueEntry.placeId != previous.placeId || uniqueEntry.placeName != previous.placeName) &&
            !isManualCategoryForActiveMode(uniqueEntry.id)
        ) {
            val selectedKind = places.firstOrNull { place ->
                place.id == uniqueEntry.placeId ||
                    (!uniqueEntry.placeName.isNullOrBlank() && place.name == uniqueEntry.placeName)
            }?.kind
            if (preferences.multiLevelExpenseEnabled) {
                automaticMultiCategories(uniqueEntry, selectedKind).takeIf { it.isNotEmpty() }?.let { categories ->
                    uniqueEntry.copy(category = categories.first(), multiLevelCategories = categories)
                } ?: uniqueEntry
            } else {
                defaultCategoryForPlace(selectedKind, uniqueEntry)?.let { uniqueEntry.copy(category = it) } ?: uniqueEntry
            }
        } else uniqueEntry
        val modeAware = rememberCategoryForActiveMode(classified)
        val savedId = database.saveEntry(modeAware)
        if (uniqueEntry.id == 0L && !uniqueEntry.placeName.isNullOrBlank()) {
            entryRuleMemory.markManualPlace(savedId)
        }
        entries = database.allEntries()
        return savedId
    }

    fun considerClipboardText(text: String) {
        if (!preferences.autoClipboardRecognition) return
        if (clipboardSuggestions.isNotEmpty()) return
        val suggestions = ClipboardExpenseParser.parseAll(text)
        if (suggestions.isEmpty()) return
        if (suggestions.first().fingerprint == preferencesStore.lastClipboardFingerprint()) return
        clipboardSuggestions = suggestions
    }

    fun confirmClipboardSuggestion(timestamp: Long = System.currentTimeMillis()) {
        val suggestions = clipboardSuggestions
        if (suggestions.isEmpty()) return
        preferencesStore.rememberClipboardFingerprint(suggestions.first().fingerprint)
        suggestions.forEachIndexed { index, suggestion ->
            saveEntry(
                LedgerEntry(
                    title = suggestion.title,
                    amountCents = suggestion.amountCents,
                    type = EntryType.EXPENSE,
                    timestamp = timestamp - index
                )
            )
        }
        clipboardSuggestions = emptyList()
    }

    fun dismissClipboardSuggestion() {
        clipboardSuggestions.firstOrNull()?.let { preferencesStore.rememberClipboardFingerprint(it.fingerprint) }
        clipboardSuggestions = emptyList()
    }

    fun deleteEntry(entry: LedgerEntry) {
        database.deleteEntry(entry.id)
        entries = database.allEntries()
        recycleBinEntries = database.allRecycleBinEntries()
    }

    fun deleteEntries(ids: Set<Long>) {
        database.deleteEntries(ids)
        entries = database.allEntries()
        recycleBinEntries = database.allRecycleBinEntries()
    }

    fun restoreEntries(deleted: List<LedgerEntry>) {
        if (deleted.isEmpty()) return
        database.discardRecycleCopies(deleted.map { it.id }.toSet())
        deleted.forEach { original ->
            val restored = if (original.type == EntryType.NOTE) {
                entries.firstOrNull {
                    it.type == EntryType.NOTE && icu.freefeng.singleentry.ui.isSameDay(it.timestamp, original.timestamp)
                }?.let { original.copy(id = it.id) } ?: original.copy(id = 0)
            } else original.copy(id = 0)
            database.saveEntry(restored)
        }
        entries = database.allEntries()
        recycleBinEntries = database.allRecycleBinEntries()
    }

    fun restoreRecycleBinEntry(recycleId: Long) {
        if (database.restoreRecycleBinEntry(recycleId)) {
            entries = database.allEntries()
            recycleBinEntries = database.allRecycleBinEntries()
        }
    }

    fun clearRecycleBin() {
        database.clearRecycleBin()
        recycleBinEntries = emptyList()
    }

    fun savePlace(place: Place) {
        val cleanPlace = sanitizePlace(place)
        val duplicate = places.firstOrNull { existing ->
            existing.id != cleanPlace.id &&
                canonicalPlaceKey(existing.name, existing.kind) ==
                canonicalPlaceKey(cleanPlace.name, cleanPlace.kind)
        }
        if (duplicate != null) return
        database.savePlace(cleanPlace)
        places = database.allPlaces()
        entries = database.allEntries()
        PlaceCatalog.addCustomPlace(CatalogPlace(cleanPlace.name, cleanPlace.kind, "用户添加"))
    }

    fun addPlaceFromEntry(place: Place): Place {
        val cleanPlace = sanitizePlace(place)
        places.firstOrNull { existing ->
            existing.name.equals(cleanPlace.name, ignoreCase = true) ||
                (existing.kind == cleanPlace.kind &&
                    canonicalPlaceKey(existing.name, existing.kind) ==
                    canonicalPlaceKey(cleanPlace.name, cleanPlace.kind))
        }?.let { return it }

        val savedId = database.savePlace(cleanPlace)
        places = database.allPlaces()
        entries = database.allEntries()
        val savedPlace = places.firstOrNull { it.id == savedId } ?: cleanPlace.copy(id = savedId)
        PlaceCatalog.addCustomPlace(CatalogPlace(savedPlace.name, savedPlace.kind, "用户添加"))
        return savedPlace
    }

    fun previewMoreFeature(action: MoreFeatureAction) {
        if (moreFeatureState is MoreFeatureState.Running) return
        pendingMoreFeatureEntries = emptyList()
        pendingMoreFeaturePlaces = emptyList()
        pendingCloudPlaceKeys = emptySet()
        pendingCorrectionRecords = emptyList()
        if (action == MoreFeatureAction.UPLOAD_LOGS) {
            pendingCorrectionRecords = tagCorrectionJournal.snapshot()
            launchMoreFeatureOperation { uploadPendingCorrections() }
            return
        }
        val total = when (action) {
            MoreFeatureAction.RECOGNIZE_TAGS,
            MoreFeatureAction.RECOGNIZE_PLACES,
            MoreFeatureAction.SYNC_TAGS -> entries.count { it.type == EntryType.EXPENSE }
            MoreFeatureAction.SYNC_PLACES -> places.size
            MoreFeatureAction.UPLOAD_LOGS -> 0
        }
        moreFeatureState = MoreFeatureState.Running(action, 0, total)
        val entrySnapshot = entries
        val placeSnapshot = places
        launchMoreFeatureOperation {
            val preview = when (action) {
                MoreFeatureAction.RECOGNIZE_TAGS -> withContext(Dispatchers.Default) {
                    buildTagRecognitionPreview(entrySnapshot)
                }
                MoreFeatureAction.RECOGNIZE_PLACES -> withContext(Dispatchers.Default) {
                    buildPlaceRecognitionPreview(entrySnapshot, placeSnapshot)
                }
                MoreFeatureAction.SYNC_TAGS -> withContext(Dispatchers.Default) {
                    buildTagSyncPreview(entrySnapshot)
                }
                MoreFeatureAction.SYNC_PLACES -> {
                    val cloudPlaces = withContext(Dispatchers.IO) {
                        PlaceCloudCatalogManager.fetch().getOrElse {
                            error("无法读取云端常见地点，请检查网络后重试")
                        }
                    }
                    withContext(Dispatchers.Default) {
                        buildPlaceSyncPreview(placeSnapshot, cloudPlaces)
                    }
                }
                MoreFeatureAction.UPLOAD_LOGS -> buildCorrectionLogPreview()
            }
            currentCoroutineContext().ensureActive()
            moreFeatureState = MoreFeatureState.Preview(action, preview)
        }
    }

    fun confirmMoreFeatureAction() {
        val preview = moreFeatureState as? MoreFeatureState.Preview ?: return
        launchMoreFeatureOperation {
            when (preview.action) {
                MoreFeatureAction.RECOGNIZE_TAGS,
                MoreFeatureAction.RECOGNIZE_PLACES,
                MoreFeatureAction.SYNC_TAGS -> applyPendingEntryUpdates(preview.action)
                MoreFeatureAction.SYNC_PLACES -> syncPendingPlaces()
                MoreFeatureAction.UPLOAD_LOGS -> uploadPendingCorrections()
            }
        }
    }

    fun dismissMoreFeaturePreviewItem(itemKey: String) {
        val preview = moreFeatureState as? MoreFeatureState.Preview ?: return
        if (preview.action != MoreFeatureAction.RECOGNIZE_TAGS) return
        val entryId = itemKey.toLongOrNull() ?: return
        val rejectedUpdate = pendingMoreFeatureEntries.firstOrNull { it.id == entryId } ?: return
        val sourceEntry = entries.firstOrNull { it.id == entryId } ?: return
        val candidateCategories = if (preferences.multiLevelExpenseEnabled) {
            rejectedUpdate.multiLevelCategories.ifEmpty { listOf(rejectedUpdate.category) }
        } else {
            listOf(rejectedUpdate.category)
        }
        entryRuleMemory.dismissTagRecognitionProposal(
            entry = sourceEntry,
            multiLevelEnabled = preferences.multiLevelExpenseEnabled,
            candidateCategories = candidateCategories
        )
        pendingMoreFeatureEntries = pendingMoreFeatureEntries.filterNot { it.id == entryId }
        moreFeatureState = preview.copy(items = preview.items.filterNot { it.key == itemKey })
    }

    fun dismissMoreFeatureState() {
        if (moreFeatureState !is MoreFeatureState.Running) moreFeatureState = MoreFeatureState.Idle
    }

    fun uploadProblems(issues: List<ProblemIssueDraft>) {
        if (problemUploadState == ProblemUploadState.Uploading) return
        problemUploadState = ProblemUploadState.Uploading
        viewModelScope.launch {
            UserCloudSubmissionManager.uploadProblems(getApplication(), issues).fold(
                onSuccess = { problemUploadState = ProblemUploadState.Success("问题已上传，感谢你的反馈") },
                onFailure = { error ->
                    problemUploadState = ProblemUploadState.Error(error.message ?: "问题上传失败，请稍后重试")
                }
            )
        }
    }

    fun dismissProblemUploadState() {
        if (problemUploadState != ProblemUploadState.Uploading) {
            problemUploadState = ProblemUploadState.Idle
        }
    }

    fun cancelMoreFeatureAction() {
        moreFeatureJob?.cancel()
        moreFeatureJob = null
        pendingMoreFeatureEntries = emptyList()
        pendingMoreFeaturePlaces = emptyList()
        pendingCloudPlaceKeys = emptySet()
        pendingCorrectionRecords = emptyList()
        moreFeatureState = MoreFeatureState.Idle
    }

    private fun launchMoreFeatureOperation(block: suspend () -> Unit) {
        moreFeatureJob?.cancel()
        val operation = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                moreFeatureState = MoreFeatureState.Error(error.message ?: "处理失败，请稍后重试")
            } finally {
                if (moreFeatureJob === currentCoroutineContext()[Job]) moreFeatureJob = null
            }
        }
        moreFeatureJob = operation
        operation.start()
    }

    private fun buildTagRecognitionPreview(sourceEntries: List<LedgerEntry>): List<MoreFeaturePreviewItem> {
        val updates = mutableListOf<LedgerEntry>()
        val preview = mutableListOf<MoreFeaturePreviewItem>()
        sourceEntries.filter { it.type == EntryType.EXPENSE }.forEach { entry ->
            if (!isManualCategoryForActiveMode(entry.id)) {
                val recognizedCategories = if (preferences.multiLevelExpenseEnabled) {
                    entryRuleMemory.multiExpenseCategories(entry.title)
                        .filter(::isMultiExpenseCategory)
                        .ifEmpty {
                            listOfNotNull(
                                entryRuleMemory.expenseCategory(entry.title)?.takeIf(::isMultiExpenseCategory)
                                    ?: classifyMultiExpense("${entry.title} ${entry.note}")
                            )
                        }
                } else {
                    listOfNotNull(entryRuleMemory.expenseCategory(entry.title)
                        ?.takeUnless(::isMultiExpenseCategory)
                        ?: EntryClassifier.classifyExpense("${entry.title} ${entry.note}"))
                }
                val category = recognizedCategories.firstOrNull() ?: entry.category
                val proposedCategories = if (
                    preferences.multiLevelExpenseEnabled && preferences.multiTagSelectionEnabled
                ) {
                    recognizedCategories
                } else {
                    listOf(category)
                }
                val updated = if (preferences.multiLevelExpenseEnabled) {
                    entry.copy(
                        category = category,
                        multiLevelCategory = category,
                        multiLevelCategories = if (preferences.multiTagSelectionEnabled) recognizedCategories else recognizedCategories.take(1)
                    )
                } else {
                    entry.copy(category = category, singleLevelCategory = category)
                }
                val changeDetail = tagRecognitionChangeDetail(entry, proposedCategories, preferences.multiLevelExpenseEnabled)
                if (
                    category != "other" &&
                    changeDetail != null &&
                    !entryRuleMemory.isTagRecognitionProposalDismissed(
                        entry = entry,
                        multiLevelEnabled = preferences.multiLevelExpenseEnabled,
                        candidateCategories = proposedCategories
                    )
                ) {
                    updates += updated
                    preview += MoreFeaturePreviewItem(
                        entry.id.toString(),
                        entry.title,
                        changeDetail
                    )
                }
            }
        }
        pendingMoreFeatureEntries = updates
        return preview
    }

    private suspend fun buildPlaceRecognitionPreview(
        sourceEntries: List<LedgerEntry>,
        sourcePlaces: List<Place>
    ): List<MoreFeaturePreviewItem> {
        val updates = mutableListOf<LedgerEntry>()
        val preview = mutableListOf<MoreFeaturePreviewItem>()
        val expenseEntries = sourceEntries.filter { it.type == EntryType.EXPENSE }
        expenseEntries.forEachIndexed { index, entry ->
            currentCoroutineContext().ensureActive()
            if (index % 24 == 0) {
                yield()
                withContext(Dispatchers.Main.immediate) {
                    moreFeatureState = MoreFeatureState.Running(
                        MoreFeatureAction.RECOGNIZE_PLACES,
                        index,
                        expenseEntries.size
                    )
                }
            }
            if (entry.placeName.isNullOrBlank() && !entryRuleMemory.isManualPlace(entry.id)) {
                PlaceRecognizer.recognize(entry.title, sourcePlaces)?.let { place ->
                    updates += entry.copy(placeId = place.id, placeName = place.name)
                    preview += MoreFeaturePreviewItem(
                        entry.id.toString(),
                        entry.title,
                        "地点：${place.name}"
                    )
                }
            }
        }
        withContext(Dispatchers.Main.immediate) {
            moreFeatureState = MoreFeatureState.Running(
                MoreFeatureAction.RECOGNIZE_PLACES,
                expenseEntries.size,
                expenseEntries.size
            )
        }
        pendingMoreFeatureEntries = updates
        return preview
    }

    private fun buildTagSyncPreview(sourceEntries: List<LedgerEntry>): List<MoreFeaturePreviewItem> {
        val updates = buildExpenseTagSyncUpdates(
            sourceEntries = sourceEntries,
            multiLevelEnabled = preferences.multiLevelExpenseEnabled,
            multiTagSelectionEnabled = preferences.multiTagSelectionEnabled,
            isManual = ::isManualCategoryForActiveMode,
            singleRule = entryRuleMemory::expenseCategory,
            multiRule = entryRuleMemory::multiExpenseCategories
        )
        pendingMoreFeatureEntries = updates
        return updates.map {
            val previous = sourceEntries.first { current -> current.id == it.id }
            val before = previous.activeCategoryLabels(preferences.multiLevelExpenseEnabled)
            val after = it.activeCategoryLabels(preferences.multiLevelExpenseEnabled)
            MoreFeaturePreviewItem(
                it.id.toString(),
                it.title,
                "$before → $after"
            )
        }
    }

    private fun buildPlaceSyncPreview(
        sourcePlaces: List<Place>,
        cloudPlaces: List<CatalogPlace>
    ): List<MoreFeaturePreviewItem> {
        pendingCloudPlaceKeys = cloudPlaces.mapTo(mutableSetOf()) {
            canonicalPlaceKey(it.name, it.kind)
        }
        pendingMoreFeaturePlaces = sourcePlaces.asSequence()
            .filter { it.kind != PlaceKind.OTHER }
            .filterNot { PlaceCatalog.isBuiltIn(it.name, it.kind) }
            .filterNot { canonicalPlaceKey(it.name, it.kind) in pendingCloudPlaceKeys }
            .distinctBy { canonicalPlaceKey(it.name, it.kind) }
            .toList()
        return pendingMoreFeaturePlaces.map {
            MoreFeaturePreviewItem("${it.kind.value}:${it.name}", it.name, "${it.kind.label} · 将上传到常见地点词库")
        }
    }

    private fun buildCorrectionLogPreview(): List<MoreFeaturePreviewItem> {
        pendingCorrectionRecords = tagCorrectionJournal.snapshot()
        return pendingCorrectionRecords.map { record ->
            val type = EntryType.from(record.entryType)
            fun label(value: String): String = if (type == EntryType.INCOME) {
                incomeSourceOf(value)?.label ?: value
            } else {
                categoryOf(value).label
            }
            MoreFeaturePreviewItem(
                key = record.id,
                title = record.title.ifBlank { "未命名账目" },
                detail = "${record.beforeCategories.joinToString("、", transform = ::label)} → " +
                    record.afterCategories.joinToString("、", transform = ::label)
            )
        }
    }

    private suspend fun uploadPendingCorrections() {
        val records = pendingCorrectionRecords
        if (records.isEmpty()) {
            moreFeatureState = MoreFeatureState.Success(
                "暂时没有需要处理的内容",
                MoreFeatureAction.UPLOAD_LOGS
            )
            return
        }
        moreFeatureState = MoreFeatureState.Running(MoreFeatureAction.UPLOAD_LOGS, 0, records.size)
        val result = UserCloudSubmissionManager.uploadCorrections(records)
        result.fold(
            onSuccess = {
                tagCorrectionJournal.remove(records.mapTo(mutableSetOf(), TagCorrectionRecord::id))
                pendingCorrectionRecords = emptyList()
                moreFeatureState = MoreFeatureState.Success("已上传日志", MoreFeatureAction.UPLOAD_LOGS)
            },
            onFailure = { error ->
                moreFeatureState = MoreFeatureState.Error(
                    error.message ?: "日志上传失败，请稍后重试",
                    MoreFeatureAction.UPLOAD_LOGS
                )
            }
        )
    }

    private suspend fun applyPendingEntryUpdates(action: MoreFeatureAction) {
        val updates = pendingMoreFeatureEntries
        if (updates.isEmpty()) {
            moreFeatureState = MoreFeatureState.Success("没有需要修改的账目")
            return
        }
        updates.forEachIndexed { index, entry ->
            currentCoroutineContext().ensureActive()
            moreFeatureState = MoreFeatureState.Running(action, index, updates.size)
            withContext(Dispatchers.IO) { database.saveEntry(entry) }
            delay(24)
            moreFeatureState = MoreFeatureState.Running(action, index + 1, updates.size)
        }
        entries = database.allEntries()
        pendingMoreFeatureEntries = emptyList()
        moreFeatureState = MoreFeatureState.Success("已完成 ${updates.size} 条账目的处理")
    }

    private suspend fun syncPendingPlaces() {
        val targets = pendingMoreFeaturePlaces
        if (targets.isEmpty()) {
            moreFeatureState = MoreFeatureState.Success("没有需要上传的自定义地点")
            return
        }
        var succeeded = 0
        val knownKeys = pendingCloudPlaceKeys.toMutableSet()
        targets.forEachIndexed { index, place ->
            currentCoroutineContext().ensureActive()
            moreFeatureState = MoreFeatureState.Running(MoreFeatureAction.SYNC_PLACES, index, targets.size)
            val result = withContext(Dispatchers.IO) {
                PlaceCloudCatalogManager.publish(place, knownKeys)
            }
            if (result.isSuccess) {
                succeeded++
                knownKeys += canonicalPlaceKey(place.name, place.kind)
            }
            moreFeatureState = MoreFeatureState.Running(MoreFeatureAction.SYNC_PLACES, index + 1, targets.size)
        }
        pendingMoreFeaturePlaces = emptyList()
        pendingCloudPlaceKeys = emptySet()
        moreFeatureState = if (succeeded == targets.size) {
            MoreFeatureState.Success("已同步 $succeeded 个自定义地点")
        } else {
            MoreFeatureState.Error("已同步 $succeeded/${targets.size}，其余地点将在网络或云盘恢复后重试")
        }
    }

    private fun automaticCategory(entry: LedgerEntry): String =
        if (preferences.multiLevelExpenseEnabled) {
            classifyMultiExpense("${entry.title} ${entry.note}")
                ?: singleCategoryToMultiExpense(EntryClassifier.classifyExpense("${entry.title} ${entry.note}"))
        } else {
            EntryClassifier.classifyExpense("${entry.title} ${entry.note}")
        }

    private fun isManualCategoryForActiveMode(entryId: Long): Boolean =
        if (preferences.multiLevelExpenseEnabled) {
            entryRuleMemory.isManualMultiCategory(entryId)
        } else {
            entryRuleMemory.isManualCategory(entryId)
        }

    private fun automaticMultiCategories(entry: LedgerEntry, kind: PlaceKind? = null): List<String> {
        val text = "${entry.title} ${entry.note}"
        val leaves = classifyMultiExpenseLeaves(text)
        if (preferences.multiTagSelectionEnabled && leaves.isNotEmpty()) return leaves
        return listOfNotNull(
            leaves.firstOrNull()
                ?: classifyMultiExpenseForPlace(text, kind)
                ?: classifyMultiExpense(text)
                ?: singleCategoryToMultiExpense(EntryClassifier.classifyExpense(text))
        )
    }

    private fun rememberCategoryForActiveMode(entry: LedgerEntry): LedgerEntry {
        if (entry.type != EntryType.EXPENSE) return entry
        val text = "${entry.title} ${entry.note}"
        return if (preferences.multiLevelExpenseEnabled) {
            val single = entry.singleLevelCategory
                ?: entry.category.takeUnless(::isMultiExpenseCategory)
                ?: EntryClassifier.classifyExpense(text)
            val multi = entry.category.takeIf(::isMultiExpenseCategory)
                ?: entry.multiLevelCategory?.takeIf(::isMultiExpenseCategory)
                ?: classifyMultiExpense(text)
                ?: singleCategoryToMultiExpense(single)
            val stored = entry.multiLevelCategories.filter(::isMultiExpenseCategory)
            val categories = when {
                stored.isNotEmpty() && multi in stored -> stored
                entry.category.takeIf(::isMultiExpenseCategory) != null -> listOf(multi)
                preferences.multiTagSelectionEnabled -> classifyMultiExpenseLeaves(text).ifEmpty { listOf(multi) }
                else -> listOf(multi)
            }
            val primary = multi.takeIf(categories::contains) ?: categories.first()
            entry.copy(
                category = primary,
                singleLevelCategory = single,
                multiLevelCategory = primary,
                multiLevelCategories = categories
            )
        } else {
            val single = entry.category.takeUnless(::isMultiExpenseCategory)
                ?: entry.singleLevelCategory
                ?: EntryClassifier.classifyExpense(text)
            val multi = entry.multiLevelCategory ?: entry.category.takeIf(::isMultiExpenseCategory)
            entry.copy(category = single, singleLevelCategory = single, multiLevelCategory = multi)
        }
    }

    private fun defaultCategoryForPlace(kind: PlaceKind?, entry: LedgerEntry): String? {
        if (kind == null || kind == PlaceKind.OTHER) return null
        if (preferences.multiLevelExpenseEnabled) {
            return classifyMultiExpenseForPlace("${entry.title} ${entry.note}", kind)
        }
        return when (kind) {
            PlaceKind.RESTAURANT -> "meal"
            PlaceKind.TEA_DRINK -> "drink"
            PlaceKind.SUPERMARKET -> "shopping"
            PlaceKind.BAKERY -> "cake"
            PlaceKind.OTHER -> null
        }
    }

    private fun sanitizePlace(place: Place): Place {
        val cleanName = place.name.trim()
        return place.copy(
            name = cleanName,
            aliases = place.aliases.asSequence()
                .map(String::trim)
                .filter { it.isNotEmpty() && !it.equals(cleanName, ignoreCase = true) }
                .distinctBy { it.lowercase() }
                .toList()
        )
    }

    fun deletePlace(place: Place) {
        database.deletePlace(place.id)
        places = database.allPlaces()
    }

    fun updatePreferences(value: AppPreferences) {
        val categoryModeChanged = preferences.multiLevelExpenseEnabled != value.multiLevelExpenseEnabled
        preferences = value
        preferencesStore.save(value)
        DailyReminderManager.sync(getApplication(), value)
        DailyReminderManager.ensureChannel(getApplication())
        if (categoryModeChanged) {
            database.switchExpenseCategoryMode(value.multiLevelExpenseEnabled)
            entries = database.allEntries()
        }
        if (!value.autoClipboardRecognition) clipboardSuggestions = emptyList()
    }

    fun clearEntries() {
        database.deleteEntries(entries.map { it.id }.toSet())
        entries = emptyList()
        recycleBinEntries = database.allRecycleBinEntries()
        dataTransferState = DataTransferState.Success("记账记录已移入回收站，将保留 24 小时")
    }

    fun backupData(context: Context) {
        if (dataTransferState is DataTransferState.Working) return
        dataTransferState = DataTransferState.Working("正在备份…")
        val entrySnapshot = entries
        val placeSnapshot = places
        val preferenceSnapshot = preferences
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    DataTransferManager.writeBackup(context, entrySnapshot, placeSnapshot, preferenceSnapshot)
                }
            }.fold(
                onSuccess = { path ->
                    dataTransferState = DataTransferState.Success(
                        message = "备份已保存到\n$path",
                        title = "备份已完成"
                    )
                },
                onFailure = { dataTransferState = DataTransferState.Error(it.message ?: "备份失败") }
            )
        }
    }

    fun importData(context: Context, uri: Uri) {
        if (dataTransferState is DataTransferState.Working) return
        dataTransferState = DataTransferState.Working("正在导入…")
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val backup = DataTransferManager.readBackup(context, uri)
                    database.replaceAll(backup.entries, backup.places)
                    database.migrateLegacyEntryCategories()
                    preferencesStore.save(backup.preferences)
                    backup
                }
            }.fold(
                onSuccess = { backup ->
                    entries = database.allEntries()
                    places = database.allPlaces()
                    recycleBinEntries = database.allRecycleBinEntries()
                    preferences = backup.preferences
                    DailyReminderManager.sync(getApplication(), backup.preferences)
                    dataTransferState = DataTransferState.Success("已导入 ${entries.size} 笔记录和 ${places.size} 个地点")
                },
                onFailure = { dataTransferState = DataTransferState.Error(it.message ?: "导入失败") }
            )
        }
    }

    fun prepareBillFile(context: Context, uri: Uri) {
        if (billImportState == BillImportState.Working) return
        billImportState = BillImportState.Working
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { BillImportManager.readFile(context, uri) } }
                .fold(
                    onSuccess = { billImportState = BillImportState.Preview(it) },
                    onFailure = { billImportState = BillImportState.Error(it.message ?: "没有识别到账目") }
                )
        }
    }

    fun prepareBillText(text: String) {
        if (billImportState == BillImportState.Working) return
        billImportState = BillImportState.Working
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.Default) { BillImportManager.parseText(text) } }
                .fold(
                    onSuccess = { billImportState = BillImportState.Preview(it) },
                    onFailure = { billImportState = BillImportState.Error(it.message ?: "没有识别到账目") }
                )
        }
    }

    fun confirmBillImport() {
        val preview = (billImportState as? BillImportState.Preview)?.data ?: return
        billImportState = BillImportState.Working
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    preview.entries.forEach { entry ->
                        val ready = if (preferences.multiLevelExpenseEnabled && entry.type == EntryType.EXPENSE) {
                            classifyMultiExpense("${entry.title} ${entry.note}")?.let { entry.copy(category = it) } ?: entry
                        } else entry
                        database.saveEntry(ready)
                    }
                }
            }.fold(
                onSuccess = {
                    entries = database.allEntries()
                    billImportState = BillImportState.Idle
                    dataTransferState = DataTransferState.Success("已从${preview.sourceName}导入 ${preview.entries.size} 笔账目")
                },
                onFailure = { billImportState = BillImportState.Error(it.message ?: "账单写入失败") }
            )
        }
    }

    fun setBillImportDate(timestamp: Long) {
        val preview = (billImportState as? BillImportState.Preview)?.data ?: return
        val target = java.util.Calendar.getInstance().apply { timeInMillis = timestamp }
        val shifted = preview.entries.mapIndexed { index, entry ->
            java.util.Calendar.getInstance().apply {
                timeInMillis = entry.timestamp
                set(java.util.Calendar.YEAR, target.get(java.util.Calendar.YEAR))
                set(java.util.Calendar.MONTH, target.get(java.util.Calendar.MONTH))
                set(java.util.Calendar.DAY_OF_MONTH, target.get(java.util.Calendar.DAY_OF_MONTH))
                set(java.util.Calendar.SECOND, index % 59)
            }.timeInMillis.let { entry.copy(timestamp = it) }
        }
        billImportState = BillImportState.Preview(
            preview.copy(entries = shifted, requiresDate = false, inferredPreviousYearDates = emptyList())
        )
    }

    fun dismissBillImport() {
        billImportState = BillImportState.Idle
    }

    fun exportPdf(context: Context, month: String) {
        if (dataTransferState is DataTransferState.Working) return
        dataTransferState = DataTransferState.Working("正在排版 PDF…")
        val entrySnapshot = entries
        val preferenceSnapshot = preferences
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    PdfReportGenerator.writeReport(context, entrySnapshot, preferenceSnapshot, month)
                }
            }.fold(
                onSuccess = { dataTransferState = DataTransferState.Success("财务报告已保存到\n${it.displayPath}", it) },
                onFailure = { dataTransferState = DataTransferState.Error(it.message ?: "PDF 导出失败") }
            )
        }
    }

    fun exportMarkdown(context: Context, month: String) {
        if (dataTransferState is DataTransferState.Working) return
        dataTransferState = DataTransferState.Working("正在整理 Markdown…")
        val snapshot = entries
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { MarkdownBillManager.writeMonth(context, snapshot, month) } }
                .fold(
                    onSuccess = { dataTransferState = DataTransferState.Success("Markdown 账单已保存到\n${it.displayPath}", it) },
                    onFailure = { dataTransferState = DataTransferState.Error(it.message ?: "Markdown 导出失败") }
                )
        }
    }

    fun exportText(context: Context, month: String) {
        if (dataTransferState is DataTransferState.Working) return
        dataTransferState = DataTransferState.Working("正在整理 TXT…")
        val snapshot = entries
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { TextBillManager.writeMonth(context, snapshot, month) } }
                .fold(
                    onSuccess = { dataTransferState = DataTransferState.Success("TXT 账单已保存到\n${it.displayPath}", it) },
                    onFailure = { dataTransferState = DataTransferState.Error(it.message ?: "TXT 导出失败") }
                )
        }
    }

    fun exportExcel(context: Context, month: String) {
        if (dataTransferState is DataTransferState.Working) return
        dataTransferState = DataTransferState.Working("正在整理 Excel…")
        val snapshot = entries
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    ExcelBillManager.writeMonth(context, snapshot, month)
                }
            }.fold(
                onSuccess = {
                    dataTransferState = DataTransferState.Success(
                        "Excel 账单已保存到\n${it.displayPath}",
                        it
                    )
                },
                onFailure = {
                    dataTransferState = DataTransferState.Error(it.message ?: "Excel 导出失败")
                }
            )
        }
    }

    fun shareBill(name: String, password: String, startDay: Long, endDay: Long, shareDays: Int) {
        if (sharedBillState is SharedBillState.Working) return
        val (start, end) = normalizedShareRange(startDay, endDay)
        val selected = entries.filter { it.timestamp in start..end }
        val expiresAt = System.currentTimeMillis() + shareDays.coerceIn(1, 365) * SharedBillManager.DAY_MILLIS
        sharedBillState = SharedBillState.Working("正在加密并上传…")
        viewModelScope.launch {
            SharedBillManager.upload(name, password, selected, start, end, expiresAt).fold(
                onSuccess = { record ->
                    SharedBillManager.saveRecord(getApplication(), record)
                    sharedBillRecords = SharedBillManager.loadRecords(getApplication())
                    sharedBillState = SharedBillState.Success("共享账单已加密上传\n请把账单名称和密码分别告诉对方")
                },
                onFailure = { sharedBillState = SharedBillState.Error(it.message ?: "共享失败") }
            )
        }
    }

    fun updateSharedBill(record: SharedBillRecord, password: String, startDay: Long, endDay: Long) {
        if (sharedBillState is SharedBillState.Working) return
        val (start, end) = normalizedShareRange(startDay, endDay)
        val selected = entries.filter { it.timestamp in start..end }
        val expiresAt = record.expiresAt.coerceAtLeast(System.currentTimeMillis() + SharedBillManager.DAY_MILLIS)
        sharedBillState = SharedBillState.Working("正在更新共享范围…")
        viewModelScope.launch {
            SharedBillManager.upload(record.name, password, selected, start, end, expiresAt, overwrite = true).fold(
                onSuccess = { updated ->
                    SharedBillManager.saveRecord(getApplication(), updated.copy(createdAt = record.createdAt))
                    sharedBillRecords = SharedBillManager.loadRecords(getApplication())
                    sharedBillState = SharedBillState.Success("共享账单范围已更新")
                },
                onFailure = { sharedBillState = SharedBillState.Error(it.message ?: "共享范围更新失败") }
            )
        }
    }

    fun extendSharedBill(record: SharedBillRecord, password: String, extraDays: Int) {
        if (sharedBillState is SharedBillState.Working) return
        val base = record.expiresAt.coerceAtLeast(System.currentTimeMillis())
        val expiresAt = base + extraDays.coerceIn(1, 365) * SharedBillManager.DAY_MILLIS
        sharedBillState = SharedBillState.Working("正在延长共享时间…")
        viewModelScope.launch {
            SharedBillManager.extend(record.name, password, expiresAt).fold(
                onSuccess = { updated ->
                    SharedBillManager.saveRecord(getApplication(), updated.copy(createdAt = record.createdAt))
                    sharedBillRecords = SharedBillManager.loadRecords(getApplication())
                    sharedBillState = SharedBillState.Success("共享时间已延长 $extraDays 天")
                },
                onFailure = { sharedBillState = SharedBillState.Error(it.message ?: "共享时间延长失败") }
            )
        }
    }

    fun deleteSharedBill(record: SharedBillRecord, password: String) {
        if (sharedBillState is SharedBillState.Working) return
        sharedBillState = SharedBillState.Working("正在删除共享账单…")
        viewModelScope.launch {
            SharedBillManager.delete(record.name, password).fold(
                onSuccess = {
                    SharedBillManager.removeRecord(getApplication(), record.id)
                    sharedBillRecords = SharedBillManager.loadRecords(getApplication())
                    sharedBillState = SharedBillState.Success("共享账单已删除")
                },
                onFailure = { sharedBillState = SharedBillState.Error(it.message ?: "共享账单删除失败") }
            )
        }
    }

    private fun normalizedShareRange(firstDay: Long, secondDay: Long): Pair<Long, Long> {
        val start = java.util.Calendar.getInstance().apply {
            timeInMillis = minOf(firstDay, secondDay)
            set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = java.util.Calendar.getInstance().apply {
            timeInMillis = maxOf(firstDay, secondDay)
            set(java.util.Calendar.HOUR_OF_DAY, 23); set(java.util.Calendar.MINUTE, 59); set(java.util.Calendar.SECOND, 59); set(java.util.Calendar.MILLISECOND, 999)
        }.timeInMillis
        return start to end
    }

    fun receiveSharedBill(name: String, password: String) {
        if (sharedBillState is SharedBillState.Working) return
        sharedBillState = SharedBillState.Working("正在验证并解密…")
        viewModelScope.launch {
            SharedBillManager.receive(name, password).fold(
                onSuccess = { imported ->
                    var skipped = 0
                    val inserted = withContext(Dispatchers.IO) {
                        var existing = database.allEntries()
                        val (fresh, duplicateCount) = EntryDuplicateDetector.onlyNew(existing, imported)
                        skipped = duplicateCount
                        fresh.forEach { entry ->
                            val merged = if (entry.type == EntryType.NOTE) {
                                existing.firstOrNull { it.type == EntryType.NOTE && icu.freefeng.singleentry.ui.isSameDay(it.timestamp, entry.timestamp) }
                                    ?.let { entry.copy(id = it.id) } ?: entry
                            } else entry.copy(id = 0)
                            database.saveEntry(merged)
                            existing = if (merged.type == EntryType.NOTE) {
                                existing.filterNot { it.id == merged.id } + merged
                            } else existing + merged
                        }
                        fresh.size
                    }
                    entries = database.allEntries()
                    sharedBillState = SharedBillState.Success(
                        if (skipped > 0) "已导入 $inserted 条新记录，自动跳过 $skipped 条重复记录"
                        else "已接收并导入 $inserted 条记录"
                    )
                },
                onFailure = { sharedBillState = SharedBillState.Error(it.message ?: "接收失败") }
            )
        }
    }

    fun dismissSharedBillMessage() {
        sharedBillState = SharedBillState.Idle
    }

    fun dismissDataTransferMessage() {
        dataTransferState = DataTransferState.Idle
    }

    fun checkForUpdates(showLatest: Boolean = false) {
        if (updateState == UpdateState.Checking) return
        updateState = UpdateState.Checking
        viewModelScope.launch {
            UpdateChecker.fetch().fold(
                onSuccess = { info ->
                    updateState = if (info.versionCode > BuildConfig.VERSION_CODE) {
                        UpdateState.Available(info)
                    } else if (showLatest) {
                        UpdateState.Latest
                    } else {
                        UpdateState.Idle
                    }
                },
                onFailure = { error ->
                    updateState = if (showLatest) {
                        UpdateState.Error(error.message ?: "暂时无法检查更新")
                    } else {
                        UpdateState.Idle
                    }
                }
            )
        }
    }

    fun dismissUpdateMessage() {
        updateState = UpdateState.Idle
    }

    internal fun dismissReleaseHighlights() {
        if (releaseHighlights == null) return
        preferencesStore.acknowledgeRelease(BuildConfig.VERSION_NAME)
        releaseHighlights = null
    }

    override fun onCleared() {
        database.close()
        super.onCleared()
    }
}

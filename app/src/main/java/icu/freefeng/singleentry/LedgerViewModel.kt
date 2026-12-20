package icu.freefeng.singleentry

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import icu.freefeng.singleentry.data.AppPreferences
import icu.freefeng.singleentry.data.AssistantAppAction
import icu.freefeng.singleentry.data.AssistantSettingsStore
import icu.freefeng.singleentry.data.BillImportManager
import icu.freefeng.singleentry.data.BillImportPreview
import icu.freefeng.singleentry.data.ClipboardExpenseParser
import icu.freefeng.singleentry.data.ClipboardExpenseSuggestion
import icu.freefeng.singleentry.data.clipboardExpenseTimestamp
import icu.freefeng.singleentry.data.CloudUnavailableException
import icu.freefeng.singleentry.data.ProjectDirectory
import icu.freefeng.singleentry.data.directoryAvailable
import icu.freefeng.singleentry.data.projectCloudClient
import icu.freefeng.singleentry.data.DataTransferManager
import icu.freefeng.singleentry.data.DailyReminderManager
import icu.freefeng.singleentry.data.EntryClassifier
import icu.freefeng.singleentry.data.EntryRuleMemory
import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.tagRecognitionChangeDetail
import icu.freefeng.singleentry.data.BillExportFormat
import icu.freefeng.singleentry.data.BillExportSnapshot
import icu.freefeng.singleentry.data.writeBillExport
import icu.freefeng.singleentry.data.preparePdfAnalysis
import icu.freefeng.singleentry.data.PdfAnalysisResult
import icu.freefeng.singleentry.data.ExportedDocument
import icu.freefeng.singleentry.data.LedgerDatabase
import icu.freefeng.singleentry.data.LedgerEntry
import icu.freefeng.singleentry.data.Place
import icu.freefeng.singleentry.data.PlaceCatalog
import icu.freefeng.singleentry.data.PlaceCloudCatalogManager
import icu.freefeng.singleentry.data.CatalogPlace
import icu.freefeng.singleentry.data.PlaceKind
import icu.freefeng.singleentry.data.PlaceRecognizer
import icu.freefeng.singleentry.data.PlaceRecognitionProposal
import icu.freefeng.singleentry.data.PreferencesStore
import icu.freefeng.singleentry.data.RecycleBinEntry
import icu.freefeng.singleentry.data.SharedBillManager
import icu.freefeng.singleentry.data.SharedBillRecord
import icu.freefeng.singleentry.data.ProblemIssueDraft
import icu.freefeng.singleentry.data.TagCorrectionJournal
import icu.freefeng.singleentry.data.TagCorrectionRecord
import icu.freefeng.singleentry.data.UserCloudSubmissionManager
import icu.freefeng.singleentry.data.categoryOf
import icu.freefeng.singleentry.data.incomeSourceOf
import icu.freefeng.singleentry.data.canonicalMultiExpenseCategory
import icu.freefeng.singleentry.data.shareableCatalogPlace
import icu.freefeng.singleentry.data.toAliasSuggestion
import icu.freefeng.singleentry.data.withMultiExpenseTags
import icu.freefeng.singleentry.data.withExpenseTags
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
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.yield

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
    class AnalysisFailed(val message: String, val exportWithoutAnalysis: () -> Unit) : DataTransferState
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
    data object Success : ProblemUploadState
    data class Error(val message: String) : ProblemUploadState
}

enum class MoreFeatureAction { RECOGNIZE_TAGS, RECOGNIZE_PLACES, SYNC_TAGS, SYNC_CLOUD }

data class MoreFeaturePreviewItem(
    val key: String,
    val title: String,
    val detail: String
)

sealed interface MoreFeatureState {
    data object Idle : MoreFeatureState
    data class Preview(
        val action: MoreFeatureAction,
        val items: List<MoreFeaturePreviewItem>,
        val notice: String? = null,
    ) : MoreFeatureState {
        val autoDismissMillis: Long? get() = if (items.isEmpty() && notice == null) 2_000L else null
    }
    data class Running(val action: MoreFeatureAction, val current: Int, val total: Int) : MoreFeatureState
    data class Success(val message: String) : MoreFeatureState
    data class Error(val message: String) : MoreFeatureState
}

private fun LedgerEntry.activeCategoryLabels(): String =
    withMultiExpenseTags().multiLevelCategories.joinToString("、") { categoryOf(it).label }

class LedgerViewModel(application: Application) : AndroidViewModel(application) {
    private val database = LedgerDatabase(application)
    private val preferencesStore = PreferencesStore(application)
    private val entryRuleMemory = EntryRuleMemory(application)
    internal val assistantRules get() = entryRuleMemory
    private val tagCorrectionJournal = TagCorrectionJournal(application)

    private val ledgerReads = LedgerReadGuard()
    internal val assistantBookkeeper = AssistantBookkeeper(
        viewModelScope, database, entryRuleMemory, AssistantSettingsStore(application), { preferences }, ::updatePreferences
    ) {
        ledgerReads.changed()
        val snapshot = ledgerReads.readLatest {
            withContext(Dispatchers.IO) { database.allEntries() to database.allRecycleBinEntries() }
        }
        entries = snapshot.first
        recycleBinEntries = snapshot.second
    }
    private fun refreshEntries() {
        ledgerReads.changed()
        entries = database.allEntries()
    }

    private fun repairKnownMultiExpenseMisclassifications(source: List<LedgerEntry>): List<LedgerEntry> =
        source.asSequence()
            // These older single-item corrections must never replace a basket of tags.
            .filter { it.type == EntryType.EXPENSE && it.multiLevelCategories.size <= 1 }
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
                corrected?.takeIf { it != entry.category && !entryRuleMemory.isManualMultiCategory(entry) }?.let {
                    entry.copy(category = it, multiLevelCategory = it, multiLevelCategories = listOf(it))
                }
            }
            .toList()

    private fun migrateRemovedMultiExpenseCategories(source: List<LedgerEntry>): List<LedgerEntry> {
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
        return source.asSequence()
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
            .toList()
    }

    private fun maintainLedger() {
        database.migratePlaceKind(
            names = PlaceCatalog.entries.filter { it.kind == PlaceKind.TEA_DRINK }.map { it.name },
            from = PlaceKind.RESTAURANT,
            to = PlaceKind.TEA_DRINK
        )
        val source = database.allEntries()
        val snackRepairs = snackTagRepairUpdates(
            source, entryRuleMemory::isManualMultiCategory, entryRuleMemory::isTagRecognitionProposalDismissed
        )
        val repairs = (snackRepairs + repairKnownMultiExpenseMisclassifications(source)).distinctBy(LedgerEntry::id)
        if (repairs.isNotEmpty()) {
            database.applyExpenseTagSync(repairs, source.associateBy(LedgerEntry::id), { original, updated ->
                entryRuleMemory.isManualMultiCategory(original) ||
                    entryRuleMemory.isTagRecognitionProposalDismissed(original, updated.multiLevelCategories)
            }) {}
        }
        val migrationSource = if (repairs.isEmpty()) source else database.allEntries()
        val migrations = migrateRemovedMultiExpenseCategories(migrationSource)
        if (migrations.isNotEmpty()) {
            database.applyExpenseTagSync(migrations, migrationSource.associateBy(LedgerEntry::id), { _, _ -> false }) {}
        }
    }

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
    var clipboardSaving by mutableStateOf(false)
        private set
    var clipboardSaveError by mutableStateOf<String?>(null)
        private set
    private var clipboardRecognitionJob: Job? = null
    var moreFeatureState by mutableStateOf<MoreFeatureState>(MoreFeatureState.Idle)
        private set
    var problemUploadState by mutableStateOf<ProblemUploadState>(ProblemUploadState.Idle)
        private set

    private var pendingMoreFeatureEntries: List<LedgerEntry> = emptyList()
    private var pendingTagSyncSources: Map<Long, LedgerEntry> = emptyMap()
    private var pendingPlaceRecognition: List<PlaceRecognitionProposal> = emptyList()
    private var pendingMoreFeaturePlaces: List<Place> = emptyList()
    private var pendingCloudPlaceKeys: Set<String> = emptySet()
    private var pendingCorrectionRecords: List<TagCorrectionRecord> = emptyList()
    private var moreFeatureJob: Job? = null

    init {
        viewModelScope.launch {
            // Let the first list render before running historical corrections.
            entries = ledgerReads.readLatest { withContext(Dispatchers.IO) { database.allEntries() } }
            delay(2_500)
            withContext(Dispatchers.IO) {
                val originalPriority = android.os.Process.getThreadPriority(android.os.Process.myTid())
                android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND)
                try {
                    maintainLedger()
                } finally {
                    android.os.Process.setThreadPriority(originalPriority)
                }
            }
            ledgerReads.changed()
            val snapshot = ledgerReads.readLatest {
                withContext(Dispatchers.IO) {
                    Triple(database.allEntries(), database.allPlaces(), database.allRecycleBinEntries())
                }
            }
            entries = snapshot.first
            places = snapshot.second
            recycleBinEntries = snapshot.third
            PlaceCatalog.mergeCustom(places.map { CatalogPlace(it.name, it.kind, "用户添加") })
        }
        viewModelScope.launch {
            delay(5_000)
            val cloudPlaces = withContext(Dispatchers.IO) { PlaceCloudCatalogManager.fetch() }
            cloudPlaces.onSuccess(PlaceCatalog::mergeCustom)
        }
    }

    fun saveEntry(value: LedgerEntry): Long {
        val entry = if (value.id == 0L) value else value.withMultiExpenseTags()
        val previous = entries.firstOrNull { it.id == entry.id && entry.id != 0L }
        if (previous != null && previous.type == entry.type) {
            when (entry.type) {
                EntryType.EXPENSE -> {
                    val nextTags = entry.multiLevelCategories
                    val previousTags = previous.multiLevelCategories
                    if (nextTags != previousTags) {
                        entryRuleMemory.rememberMultiExpense(entry.title, nextTags)
                        entryRuleMemory.markManualMultiCategory(entry.id)
                        tagCorrectionJournal.append(
                            entryType = entry.type,
                            title = entry.title,
                            note = entry.note,
                            beforeCategories = previousTags,
                            afterCategories = nextTags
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
                        afterCategories = listOf(it)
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
                EntryType.EXPENSE -> classifyNewExpense(uniqueEntry, places, preferences.multiTagSelectionEnabled)
                EntryType.INCOME -> uniqueEntry.copy(
                    category = "income",
                    incomeSource = entryRuleMemory.incomeSource(uniqueEntry.title)
                        ?: uniqueEntry.incomeSource
                        ?: EntryClassifier.classifyIncome(uniqueEntry.title)
                )
                EntryType.NOTE -> uniqueEntry.copy(amountCents = 0, category = "note", incomeSource = null, placeId = null, placeName = null)
            }
        } else if (
            uniqueEntry.type == EntryType.EXPENSE &&
            previous != null &&
            (uniqueEntry.placeId != previous.placeId || uniqueEntry.placeName != previous.placeName ||
                uniqueEntry.title != previous.title || uniqueEntry.note != previous.note) &&
            !entryRuleMemory.isManualMultiCategory(uniqueEntry)
        ) {
            val selectedKind = places.firstOrNull { place ->
                place.id == uniqueEntry.placeId ||
                    (!uniqueEntry.placeName.isNullOrBlank() && place.name == uniqueEntry.placeName)
            }?.kind
            val explicit = entryRuleMemory.exactExpenseTags(uniqueEntry.title)
            val categories = when {
                explicit.isEmpty() -> recognizedExpenseTags(uniqueEntry, preferences.multiTagSelectionEnabled,
                    entryRuleMemory.multiExpenseCategories(uniqueEntry.title), selectedKind)
                uniqueEntry.title == previous.title -> previous.multiLevelCategories
                preferences.multiTagSelectionEnabled -> explicit
                else -> explicit.take(1)
            }
            uniqueEntry.withExpenseTags(categories)
        } else uniqueEntry
        val savedId = database.saveEntry(classified)
        if (uniqueEntry.id == 0L && !uniqueEntry.placeName.isNullOrBlank()) {
            entryRuleMemory.markManualPlace(savedId)
        }
        refreshEntries()
        return savedId
    }

    private fun classifyNewExpense(entry: LedgerEntry, availablePlaces: List<Place>, allowMultiple: Boolean): LedgerEntry {
        val recognizedPlace = if (entry.placeName.isNullOrBlank()) {
            PlaceRecognizer.recognize(entry.title, availablePlaces)
        } else null
        val selectedKind = recognizedPlace?.kind ?: availablePlaces.firstOrNull { place ->
            place.id == entry.placeId || (!entry.placeName.isNullOrBlank() && place.name == entry.placeName)
        }?.kind
        val explicit = entryRuleMemory.exactExpenseTags(entry.title)
        val categories = if (explicit.isNotEmpty()) {
            if (allowMultiple) explicit else explicit.take(1)
        } else recognizedExpenseTags(entry, allowMultiple, entryRuleMemory.multiExpenseCategories(entry.title), selectedKind)
        return entry.withExpenseTags(categories).copy(
            placeId = recognizedPlace?.id ?: entry.placeId,
            placeName = recognizedPlace?.name ?: entry.placeName,
        )
    }

    fun considerClipboardText(text: String, copiedAtMillis: Long) {
        if (!preferences.autoClipboardRecognition) return
        if (clipboardSaving || clipboardSuggestions.isNotEmpty()) return
        val options = preferences
        clipboardRecognitionJob?.cancel()
        clipboardRecognitionJob = viewModelScope.launch {
            val suggestions = withContext(Dispatchers.Default) {
                ClipboardExpenseParser.parseAll(text, options.clipboardEntryLimit,
                    options.clipboardUseEntryDates, options.clipboardSeparators, copiedAtMillis = copiedAtMillis)
            }
            if (!preferences.autoClipboardRecognition || clipboardSaving || clipboardSuggestions.isNotEmpty()) return@launch
            if (suggestions.isEmpty() || suggestions.first().fingerprint == preferencesStore.lastClipboardFingerprint()) {
                return@launch
            }
            clipboardSaveError = null
            clipboardSuggestions = suggestions
        }
    }

    fun confirmClipboardSuggestion(timestamp: Long = System.currentTimeMillis()) {
        val suggestions = clipboardSuggestions
        if (suggestions.isEmpty() || clipboardSaving) return
        val availablePlaces = places
        val allowMultiple = preferences.multiTagSelectionEnabled
        clipboardSaving = true
        clipboardSaveError = null
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val batch = suggestions.mapIndexed { index, suggestion ->
                        currentCoroutineContext().ensureActive()
                        classifyNewExpense(
                            LedgerEntry(
                                title = suggestion.title,
                                amountCents = suggestion.amountCents,
                                type = EntryType.EXPENSE,
                                timestamp = clipboardExpenseTimestamp(suggestion.date, timestamp, index),
                            ),
                            availablePlaces, allowMultiple,
                        )
                    }
                    database.insertNewEntries(batch)
                }
                clipboardSuggestions = emptyList()
                preferencesStore.rememberClipboardFingerprint(suggestions.first().fingerprint)
                refreshEntries()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                clipboardSaveError = "暂时无法保存这批账目，请重试。"
            } finally {
                clipboardSaving = false
            }
        }
    }

    fun dismissClipboardSuggestion() {
        if (clipboardSaving) return
        clipboardSuggestions.firstOrNull()?.let { preferencesStore.rememberClipboardFingerprint(it.fingerprint) }
        clipboardSuggestions = emptyList()
        clipboardSaveError = null
    }

    fun deleteEntry(entry: LedgerEntry) {
        database.deleteEntry(entry.id)
        refreshEntries()
        recycleBinEntries = database.allRecycleBinEntries()
    }

    fun deleteEntries(ids: Set<Long>) {
        database.deleteEntries(ids)
        refreshEntries()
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
        refreshEntries()
        recycleBinEntries = database.allRecycleBinEntries()
    }

    fun restoreRecycleBinEntry(recycleId: Long) {
        if (database.restoreRecycleBinEntry(recycleId)) {
            refreshEntries()
            recycleBinEntries = database.allRecycleBinEntries()
        }
    }

    fun clearRecycleBin() {
        database.clearRecycleBin()
        ledgerReads.changed()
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
        refreshEntries()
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
        refreshEntries()
        val savedPlace = places.firstOrNull { it.id == savedId } ?: cleanPlace.copy(id = savedId)
        PlaceCatalog.addCustomPlace(CatalogPlace(savedPlace.name, savedPlace.kind, "用户添加"))
        return savedPlace
    }

    fun previewMoreFeature(action: MoreFeatureAction) = previewMoreFeature(action, entries)

    internal fun previewAssistantTags(request: AssistantAppAction) {
        val selected = request.tagReviewEntries(entries, System.currentTimeMillis(), java.time.ZoneId.systemDefault())
        previewMoreFeature(MoreFeatureAction.RECOGNIZE_TAGS, selected)
    }

    private fun previewMoreFeature(action: MoreFeatureAction, entrySnapshot: List<LedgerEntry>) {
        if (moreFeatureState is MoreFeatureState.Running) return
        pendingPlaceRecognition = emptyList()
        pendingMoreFeatureEntries = emptyList()
        pendingTagSyncSources = emptyMap()
        pendingMoreFeaturePlaces = emptyList()
        pendingCloudPlaceKeys = emptySet()
        pendingCorrectionRecords = emptyList()
        val total = when (action) {
            MoreFeatureAction.RECOGNIZE_TAGS,
            MoreFeatureAction.RECOGNIZE_PLACES,
            MoreFeatureAction.SYNC_TAGS -> entrySnapshot.count { it.type == EntryType.EXPENSE }
            MoreFeatureAction.SYNC_CLOUD -> places.size
        }
        moreFeatureState = MoreFeatureState.Running(action, 0, total)
        val placeSnapshot = places
        launchMoreFeatureOperation {
            val preview = when (action) {
                MoreFeatureAction.RECOGNIZE_TAGS -> MoreFeatureState.Preview(action, withContext(Dispatchers.Default) {
                    buildTagRecognitionPreview(entrySnapshot)
                })
                MoreFeatureAction.RECOGNIZE_PLACES -> MoreFeatureState.Preview(action, withContext(Dispatchers.Default) {
                    buildPlaceRecognitionPreview(entrySnapshot, placeSnapshot)
                })
                MoreFeatureAction.SYNC_TAGS -> MoreFeatureState.Preview(action, withContext(Dispatchers.Default) {
                    buildTagSyncPreview(entrySnapshot)
                })
                MoreFeatureAction.SYNC_CLOUD -> buildCloudSyncPreview(placeSnapshot)
            }
            currentCoroutineContext().ensureActive()
            moreFeatureState = preview
        }
    }

    fun confirmMoreFeatureAction() {
        val preview = moreFeatureState as? MoreFeatureState.Preview ?: return
        if (preview.items.isEmpty()) return
        launchMoreFeatureOperation {
            when (preview.action) {
                MoreFeatureAction.RECOGNIZE_TAGS,
                MoreFeatureAction.RECOGNIZE_PLACES,
                MoreFeatureAction.SYNC_TAGS -> applyPendingEntryUpdates(preview.action)
                MoreFeatureAction.SYNC_CLOUD -> syncPendingCloud(placesUnchecked = preview.notice != null)
            }
        }
    }

    fun dismissMoreFeaturePreviewItem(itemKey: String) {
        val preview = moreFeatureState as? MoreFeatureState.Preview ?: return
        when (preview.action) {
            MoreFeatureAction.SYNC_CLOUD -> {
                pendingMoreFeaturePlaces = pendingMoreFeaturePlaces.filterNot { placePreviewKey(it) == itemKey }
                pendingCorrectionRecords = pendingCorrectionRecords.filterNot { aliasPreviewKey(it) == itemKey }
            }
            MoreFeatureAction.RECOGNIZE_TAGS, MoreFeatureAction.SYNC_TAGS -> {
                dismissTagRecognitionProposal(itemKey)
            }
            else -> return
        }
        moreFeatureState = preview.copy(items = preview.items.filterNot { it.key == itemKey })
    }

    private fun dismissTagRecognitionProposal(itemKey: String) {
        val entryId = itemKey.toLongOrNull() ?: return
        val rejectedUpdate = pendingMoreFeatureEntries.firstOrNull { it.id == entryId } ?: return
        val sourceEntry = pendingTagSyncSources[entryId] ?: entries.firstOrNull { it.id == entryId }
        if (sourceEntry != null) {
            entryRuleMemory.dismissTagRecognitionProposal(
                entry = sourceEntry,
                candidateCategories = rejectedUpdate.multiLevelCategories
            )
        }
        pendingMoreFeatureEntries = pendingMoreFeatureEntries.filterNot { it.id == entryId }
        pendingTagSyncSources = pendingTagSyncSources - entryId
    }

    fun dismissMoreFeatureState() {
        if (moreFeatureState !is MoreFeatureState.Running) moreFeatureState = MoreFeatureState.Idle
    }

    fun uploadProblems(issues: List<ProblemIssueDraft>) {
        if (problemUploadState == ProblemUploadState.Uploading) return
        problemUploadState = ProblemUploadState.Uploading
        viewModelScope.launch {
            UserCloudSubmissionManager.uploadProblems(getApplication(), issues).fold(
                onSuccess = { problemUploadState = ProblemUploadState.Success },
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
        pendingPlaceRecognition = emptyList()
        pendingMoreFeatureEntries = emptyList()
        pendingTagSyncSources = emptyMap()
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

    internal fun recognizedTagUpdates(sourceEntries: List<LedgerEntry>): List<LedgerEntry> =
        buildRecognizedExpenseUpdates(
            sourceEntries, preferences.multiTagSelectionEnabled,
            entryRuleMemory::isManualMultiCategory, entryRuleMemory::isTagRecognitionProposalDismissed,
            entryRuleMemory::multiExpenseCategories
        )

    private fun buildTagRecognitionPreview(sourceEntries: List<LedgerEntry>): List<MoreFeaturePreviewItem> {
        val updates = recognizedTagUpdates(sourceEntries)
        val sources = sourceEntries.associateBy(LedgerEntry::id)
        pendingMoreFeatureEntries = updates
        pendingTagSyncSources = updates.associate { it.id to sources.getValue(it.id) }
        return updates.map { updated ->
            val original = sources.getValue(updated.id)
            val details = requireNotNull(tagRecognitionChangeDetail(original, updated.multiLevelCategories))
            MoreFeaturePreviewItem(updated.id.toString(), updated.title, details)
        }
    }

    private suspend fun buildPlaceRecognitionPreview(
        sourceEntries: List<LedgerEntry>,
        sourcePlaces: List<Place>
    ): List<MoreFeaturePreviewItem> {
        val proposals = mutableListOf<PlaceRecognitionProposal>()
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
            if (entry.placeId == null && entry.placeName.isNullOrBlank() && !entryRuleMemory.isManualPlace(entry.id)) {
                PlaceRecognizer.recognize(entry.title, sourcePlaces)?.let { place ->
                    proposals += PlaceRecognitionProposal(entry, place)
                    preview += MoreFeaturePreviewItem(
                        entry.id.toString(),
                        entry.title,
                        "地点：${place.name}"
                    )
                }
            }
        }
        withContext(Dispatchers.Main.immediate) {
            pendingPlaceRecognition = proposals
            moreFeatureState = MoreFeatureState.Running(
                MoreFeatureAction.RECOGNIZE_PLACES,
                expenseEntries.size,
                expenseEntries.size
            )
        }
        return preview
    }

    private fun buildTagSyncPreview(sourceEntries: List<LedgerEntry>): List<MoreFeaturePreviewItem> {
        val updates = buildExpenseTagSyncUpdates(
            sourceEntries = sourceEntries,
            multiTagSelectionEnabled = preferences.multiTagSelectionEnabled,
            isManual = entryRuleMemory::isManualMultiCategory,
            isDismissed = entryRuleMemory::isTagRecognitionProposalDismissed,
            multiRule = entryRuleMemory::multiExpenseCategories
        )
        pendingMoreFeatureEntries = updates
        val sourcesById = sourceEntries.associateBy(LedgerEntry::id)
        pendingTagSyncSources = updates.associate { it.id to sourcesById.getValue(it.id) }
        return updates.map {
            val previous = sourcesById.getValue(it.id)
            val before = previous.activeCategoryLabels()
            val after = it.activeCategoryLabels()
            MoreFeaturePreviewItem(
                it.id.toString(),
                it.title,
                "$before → $after"
            )
        }
    }

    private suspend fun buildCloudSyncPreview(sourcePlaces: List<Place>): MoreFeatureState.Preview {
        val action = MoreFeatureAction.SYNC_CLOUD
        val tagItems = buildTagContributionPreview()
        val candidates = withContext(Dispatchers.Default) {
            sourcePlaces.asSequence()
                .mapNotNull { source -> shareableCatalogPlace(source)?.let { source.copy(name = it.name) } }
                .filterNot { PlaceCatalog.isBuiltIn(it.name, it.kind) }
                .distinctBy(::placePreviewKey)
                .toList()
        }
        if (candidates.isEmpty()) {
            if (!projectCloudClient.directoryAvailable(ProjectDirectory.CONTRIBUTIONS)) throw CloudUnavailableException()
            return MoreFeatureState.Preview(action, tagItems)
        }

        val result = withContext(Dispatchers.IO) { PlaceCloudCatalogManager.fetch() }
        val cloudPlaces = result.getOrElse { failure ->
            if (failure is CancellationException) throw failure
            if (failure is CloudUnavailableException) throw failure
            if (tagItems.isEmpty()) throw CloudUnavailableException(failure)
            return MoreFeatureState.Preview(action, tagItems, "暂时无法核对云端地点，可以先提交选中的标签识别词。")
        }
        pendingCloudPlaceKeys = cloudPlaces.mapTo(mutableSetOf()) {
            canonicalPlaceKey(it.name, it.kind)
        }
        pendingMoreFeaturePlaces = candidates.filterNot { canonicalPlaceKey(it.name, it.kind) in pendingCloudPlaceKeys }
        val placeItems = pendingMoreFeaturePlaces.map {
            MoreFeaturePreviewItem(placePreviewKey(it), it.name, it.kind.label)
        }
        return MoreFeatureState.Preview(action, placeItems + tagItems)
    }

    private fun placePreviewKey(place: Place): String = "place:${canonicalPlaceKey(place.name, place.kind)}"

    private fun aliasPreviewKey(record: TagCorrectionRecord): String = "alias:${record.id}"

    private fun buildTagContributionPreview(): List<MoreFeaturePreviewItem> {
        val eligible = tagCorrectionJournal.snapshot().mapNotNull { record ->
            record.toAliasSuggestion()?.let { record to it }
        }
        pendingCorrectionRecords = eligible.map { it.first }
        return eligible.map { (record, suggestion) ->
            val label = if (suggestion.entryType == EntryType.INCOME.value) {
                incomeSourceOf(suggestion.categoryId)?.label ?: suggestion.categoryId
            } else {
                categoryOf(suggestion.categoryId).label
            }
            MoreFeaturePreviewItem(aliasPreviewKey(record), suggestion.keyword, "标签识别词 · $label")
        }
    }

    private suspend fun applyPendingEntryUpdates(action: MoreFeatureAction) {
        val placeProposals = pendingPlaceRecognition
        val updates = pendingMoreFeatureEntries
        val sources = pendingTagSyncSources
        val total = if (action == MoreFeatureAction.RECOGNIZE_PLACES) placeProposals.size else updates.size
        if (total == 0) {
            moreFeatureState = MoreFeatureState.Success("没有需要修改的账目喔。")
            return
        }
        val operation = currentCoroutineContext()
        moreFeatureState = MoreFeatureState.Running(action, 0, total)
        val progress: (Int) -> Unit = { done ->
            if (done % 32 == 0 || done == total) {
                viewModelScope.launch {
                    if (moreFeatureJob === operation[Job]) {
                        moreFeatureState = MoreFeatureState.Running(action, done, total)
                    }
                }
            }
            operation.ensureActive()
        }
        val applied = try {
            withContext(Dispatchers.IO) {
                if (action == MoreFeatureAction.RECOGNIZE_PLACES) {
                    database.applyPlaceRecognition(placeProposals, entryRuleMemory::isManualPlace, progress)
                } else {
                    database.applyExpenseTagSync(updates, sources, { original, proposed ->
                        entryRuleMemory.isManualMultiCategory(original) ||
                            entryRuleMemory.isTagRecognitionProposalDismissed(original, proposed.multiLevelCategories)
                    }, progress)
                }
            }
        } finally {
            // Cancellation may arrive just after SQLite commits. Refresh without dropping a newer UI snapshot.
            withContext(NonCancellable + Dispatchers.Main.immediate) {
                ledgerReads.changed()
                entries = ledgerReads.readLatest { withContext(Dispatchers.IO) { database.allEntries() } }
            }
        }
        operation.ensureActive()
        pendingPlaceRecognition = emptyList()
        pendingMoreFeatureEntries = emptyList()
        pendingTagSyncSources = emptyMap()
        val skipped = total - applied
        moreFeatureState = MoreFeatureState.Success(
            "已完成 $applied 条账目的处理" +
                if (skipped > 0) "，$skipped 条已变更的账目已跳过" else ""
        )
    }

    private suspend fun syncPendingCloud(placesUnchecked: Boolean) {
        val action = MoreFeatureAction.SYNC_CLOUD
        val targets = pendingMoreFeaturePlaces
        val records = pendingCorrectionRecords
        val total = targets.size + records.size
        moreFeatureState = MoreFeatureState.Running(action, 0, total)
        var syncedPlaces = 0
        val knownKeys = pendingCloudPlaceKeys.toMutableSet()
        var unavailable = false
        for ((index, place) in targets.withIndex()) {
            currentCoroutineContext().ensureActive()
            val result = withContext(Dispatchers.IO) {
                PlaceCloudCatalogManager.publish(place, knownKeys)
            }
            (result.exceptionOrNull() as? CancellationException)?.let { throw it }
            if (result.exceptionOrNull() is CloudUnavailableException) {
                unavailable = true
                break
            }
            if (result.isSuccess) {
                syncedPlaces++
                knownKeys += canonicalPlaceKey(place.name, place.kind)
            }
            moreFeatureState = MoreFeatureState.Running(action, index + 1, total)
        }
        val submittedTags = if (unavailable || records.isEmpty()) 0 else {
            currentCoroutineContext().ensureActive()
            val result = UserCloudSubmissionManager.uploadCorrections(records)
            (result.exceptionOrNull() as? CancellationException)?.let { throw it }
            unavailable = result.exceptionOrNull() is CloudUnavailableException
            if (result.isSuccess) {
                tagCorrectionJournal.remove(records.mapTo(mutableSetOf(), TagCorrectionRecord::id))
                records.size
            } else 0
        }
        pendingMoreFeaturePlaces = emptyList()
        pendingCloudPlaceKeys = emptySet()
        pendingCorrectionRecords = emptyList()
        val incomplete = placesUnchecked || syncedPlaces + submittedTags < total
        val message = buildList {
            if (targets.isNotEmpty()) add("地点已同步 $syncedPlaces/${targets.size} 个")
            if (records.isNotEmpty()) add("标签识别词已提交 $submittedTags/${records.size} 条")
            if (placesUnchecked) add("云端地点暂未核对")
            if (unavailable) add("当前功能暂停开放，请稍后重试")
            else if (incomplete) add("其余项目可稍后重试")
        }.joinToString("，", postfix = "。")
        moreFeatureState = if (incomplete) {
            MoreFeatureState.Error(message)
        } else {
            MoreFeatureState.Success(message)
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
        ledgerReads.changed()
        places = database.allPlaces()
    }

    fun updatePreferences(value: AppPreferences) {
        val previous = preferences
        preferences = value
        preferencesStore.save(value)
        DailyReminderManager.sync(getApplication(), value)
        DailyReminderManager.ensureChannel(getApplication())
        if (!value.autoClipboardRecognition ||
            value.clipboardEntryLimit != previous.clipboardEntryLimit ||
            value.clipboardUseEntryDates != previous.clipboardUseEntryDates ||
            value.clipboardSeparators != previous.clipboardSeparators
        ) {
            clipboardRecognitionJob?.cancel()
            if (!clipboardSaving) clipboardSuggestions = emptyList()
        }
    }

    fun backupData(context: Context) {
        if (dataTransferState is DataTransferState.Working) return
        dataTransferState = DataTransferState.Working("正在备份…")
        val preferenceSnapshot = preferences
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    DataTransferManager.writeBackup(context, database.backupSnapshot(preferenceSnapshot))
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
                    preferencesStore.save(backup.preferences)
                    backup
                }
            }.fold(
                onSuccess = { backup ->
                    assistantBookkeeper.reset()
                    refreshEntries()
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
            runCatching { withContext(Dispatchers.IO) {
                BillImportManager.readFile(context, uri, preferences.multiTagSelectionEnabled)
            } }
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
            runCatching { withContext(Dispatchers.Default) {
                BillImportManager.parseText(text, allowMultiple = preferences.multiTagSelectionEnabled)
            } }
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
                    database.insertNewEntries(preview.entries)
                }
            }.fold(
                onSuccess = {
                    refreshEntries()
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

    fun exportBill(context: Context, snapshot: BillExportSnapshot, format: BillExportFormat) {
        if (dataTransferState is DataTransferState.Working) return
        val analyze = format == BillExportFormat.PDF && snapshot.options.run { aiAnalysis && includeSummary }
        dataTransferState = DataTransferState.Working(if (analyze) "小橘正在分析账单…" else "正在导出 ${format.label}…")
        val preferenceSnapshot = preferences
        val app = context.applicationContext
        viewModelScope.launch {
            try {
                val report = if (analyze) withContext(Dispatchers.IO) {
                    preparePdfAnalysis(snapshot) { AssistantSettingsStore(app).loadModels().library.active }
                } else null
                if (report is PdfAnalysisResult.Failed) {
                    // Do not save a plain file under the guise of an AI export. The choice is one-shot.
                    lateinit var failure: DataTransferState.AnalysisFailed
                    failure = DataTransferState.AnalysisFailed(report.reason) {
                        if (dataTransferState === failure) {
                            val plain = snapshot.copy(options = snapshot.options.copy(aiAnalysis = false), aiText = null)
                            exportBill(app, plain, format)
                        }
                    }
                    dataTransferState = failure
                    return@launch
                }
                if (analyze) dataTransferState = DataTransferState.Working("正在导出 PDF…")
                val analysis = (report as? PdfAnalysisResult.Ready)?.text
                val document = withContext(Dispatchers.IO) {
                    writeBillExport(app, snapshot.copy(aiText = analysis), format, preferenceSnapshot)
                }
                val title = when {
                    report !is PdfAnalysisResult.Ready -> "完成"
                    report.selectionOnly -> "已导出 AI 选取的账单重点"
                    else -> "已导出含 AI 分析的账单"
                }
                dataTransferState = DataTransferState.Success("${format.label} 账单已保存到\n${document.displayPath}",
                    document, title = title)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                dataTransferState = DataTransferState.Error(error.message ?: "${format.label} 导出失败")
            }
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
            SharedBillManager.upload(record.name, password, selected, start, end, expiresAt, replaceId = record.id).fold(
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
            SharedBillManager.extend(record, password, expiresAt).fold(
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
            SharedBillManager.delete(record, password).fold(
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
            val incoming = SharedBillManager.receive(name, password).getOrElse {
                if (it is CancellationException) throw it
                sharedBillState = SharedBillState.Error(it.message ?: "接收失败")
                return@launch
            }
            var committed = false
            try {
                val result = withContext(Dispatchers.IO) {
                    val operation = currentCoroutineContext()
                    database.importSharedEntries(incoming) { operation.ensureActive() }
                }
                committed = true
                ledgerReads.changed()
                entries = ledgerReads.readLatest { withContext(Dispatchers.IO) { database.allEntries() } }
                sharedBillState = SharedBillState.Success(buildString {
                    append("已导入 ${result.entries.size} 条新记录")
                    if (result.duplicates > 0) append("，跳过 ${result.duplicates} 条重复记录")
                    if (result.noteConflicts > 0) append("。已保留原有备注，跳过 ${result.noteConflicts} 条同日备注")
                })
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                sharedBillState = SharedBillState.Error(
                    if (committed) "账单已导入，刷新失败，请重新打开应用查看"
                    else "共享账单写入失败，本次未导入任何记录"
                )
            }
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
            val result = UpdateChecker.fetch(BuildConfig.VERSION_CODE)
            result.fold(
                onSuccess = { info ->
                    updateState = if (info != null && info.versionCode > BuildConfig.VERSION_CODE) {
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

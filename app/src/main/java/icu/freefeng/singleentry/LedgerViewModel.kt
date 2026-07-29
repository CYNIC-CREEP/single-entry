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
import icu.freefeng.singleentry.data.BillImportManager
import icu.freefeng.singleentry.data.BillImportPreview
import icu.freefeng.singleentry.data.ClipboardExpenseParser
import icu.freefeng.singleentry.data.ClipboardExpenseSuggestion
import icu.freefeng.singleentry.data.DataTransferManager
import icu.freefeng.singleentry.data.EntryClassifier
import icu.freefeng.singleentry.data.EntryDuplicateDetector
import icu.freefeng.singleentry.data.EntryRuleMemory
import icu.freefeng.singleentry.data.EntryType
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
import icu.freefeng.singleentry.data.categoryOf
import icu.freefeng.singleentry.data.canonicalPlaceKey
import icu.freefeng.singleentry.update.UpdateChecker
import icu.freefeng.singleentry.update.UpdateInfo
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

enum class MoreFeatureAction { RECOGNIZE_TAGS, RECOGNIZE_PLACES, SYNC_TAGS, SYNC_PLACES }

data class MoreFeaturePreviewItem(
    val key: String,
    val title: String,
    val detail: String
)

sealed interface MoreFeatureState {
    data object Idle : MoreFeatureState
    data class Preview(val action: MoreFeatureAction, val items: List<MoreFeaturePreviewItem>) : MoreFeatureState
    data class Running(val action: MoreFeatureAction, val current: Int, val total: Int) : MoreFeatureState
    data class Success(val message: String) : MoreFeatureState
    data class Error(val message: String) : MoreFeatureState
}

private const val ENTRY_CATEGORY_MIGRATION_VERSION = 1

class LedgerViewModel(application: Application) : AndroidViewModel(application) {
    private val database = LedgerDatabase(application)
    private val preferencesStore = PreferencesStore(application)
    private val entryRuleMemory = EntryRuleMemory(application)
    init {
        database.migratePlaceKind(
            names = PlaceCatalog.entries.filter { it.kind == PlaceKind.TEA_DRINK }.map { it.name },
            from = PlaceKind.RESTAURANT,
            to = PlaceKind.TEA_DRINK
        )
        database.migrateLegacyEntryCategories()
        if (preferencesStore.needsEntryCategoryMigration(ENTRY_CATEGORY_MIGRATION_VERSION)) {
            database.reclassifyRecognizedExpenseCategories()
            preferencesStore.markEntryCategoryMigration(ENTRY_CATEGORY_MIGRATION_VERSION)
        }
    }

    var entries by mutableStateOf(database.allEntries())
        private set
    var places by mutableStateOf(database.allPlaces())
        private set
    var recycleBinEntries by mutableStateOf(database.allRecycleBinEntries())
        private set
    var preferences by mutableStateOf(preferencesStore.load())
        private set
    var updateState by mutableStateOf<UpdateState>(UpdateState.Idle)
        private set
    var dataTransferState by mutableStateOf<DataTransferState>(DataTransferState.Idle)
        private set
    var billImportState by mutableStateOf<BillImportState>(BillImportState.Idle)
        private set
    var sharedBillState by mutableStateOf<SharedBillState>(SharedBillState.Idle)
        private set
    var clipboardSuggestions by mutableStateOf<List<ClipboardExpenseSuggestion>>(emptyList())
        private set
    var moreFeatureState by mutableStateOf<MoreFeatureState>(MoreFeatureState.Idle)
        private set

    private var pendingMoreFeatureEntries: List<LedgerEntry> = emptyList()
    private var pendingMoreFeaturePlaces: List<Place> = emptyList()
    private var pendingCloudPlaceKeys: Set<String> = emptySet()
    private var moreFeatureJob: Job? = null

    init {
        val localPlaces = database.allPlaces()
        PlaceCatalog.mergeCustom(localPlaces.map { CatalogPlace(it.name, it.kind, "用户添加") })
        // Preserve corrections made before provenance tracking was introduced.
        // A category that differs from the deterministic classifier is most
        // likely an intentional manual choice and must not be bulk-overwritten.
        // Newly introduced deterministic categories are the exception: their
        // historical fallback (for example 彩票 -> 娱乐 or 梯子 -> Token) was
        // generated by an older classifier, not chosen by the user.  Leave
        // those entries eligible for “一键识别标签”; explicitly tracked manual
        // category ids are still protected by EntryRuleMemory.
        val newlyRecognizableCategories = setOf("haircut", "lottery", "vpn", "shower", "laundry")
        entryRuleMemory.markManualCategories(entries.asSequence()
            .filter { it.type == EntryType.EXPENSE && it.category !in setOf("other", "food") }
            .filter {
                val detected = EntryClassifier.classifyExpense("${it.title} ${it.note}")
                detected != it.category && detected !in newlyRecognizableCategories
            }
            .map { it.id }
            .toList())
        viewModelScope.launch {
            val cloudPlaces = withContext(Dispatchers.IO) { PlaceCloudCatalogManager.fetch() }
            cloudPlaces.onSuccess(PlaceCatalog::mergeCustom)
        }
    }

    fun saveEntry(entry: LedgerEntry) {
        val previous = entries.firstOrNull { it.id == entry.id && entry.id != 0L }
        if (previous != null && previous.type == entry.type) {
            when (entry.type) {
                EntryType.EXPENSE -> if (entry.category.isNotBlank() && entry.category != previous.category) {
                    entryRuleMemory.rememberExpense(entry.title, entry.category)
                    entryRuleMemory.markManualCategory(entry.id)
                }
                EntryType.INCOME -> entry.incomeSource?.takeIf {
                    it.isNotBlank() && it != previous.incomeSource
                }?.let { entryRuleMemory.rememberIncome(entry.title, it) }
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
                    uniqueEntry.copy(
                        category = entryRuleMemory.expenseCategory(uniqueEntry.title)
                            ?: EntryClassifier.classifyExpense("${uniqueEntry.title} ${uniqueEntry.note}"),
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
        } else uniqueEntry
        val savedId = database.saveEntry(classified)
        if (uniqueEntry.id == 0L && !uniqueEntry.placeName.isNullOrBlank()) {
            entryRuleMemory.markManualPlace(savedId)
        }
        entries = database.allEntries()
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
        val cleanPlace = place.copy(name = place.name.trim())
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
        val cleanPlace = place.copy(name = place.name.trim())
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
        val total = when (action) {
            MoreFeatureAction.RECOGNIZE_TAGS,
            MoreFeatureAction.RECOGNIZE_PLACES,
            MoreFeatureAction.SYNC_TAGS -> entries.count { it.type == EntryType.EXPENSE }
            MoreFeatureAction.SYNC_PLACES -> places.size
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
            }
        }
    }

    fun dismissMoreFeatureState() {
        if (moreFeatureState !is MoreFeatureState.Running) moreFeatureState = MoreFeatureState.Idle
    }

    fun cancelMoreFeatureAction() {
        moreFeatureJob?.cancel()
        moreFeatureJob = null
        pendingMoreFeatureEntries = emptyList()
        pendingMoreFeaturePlaces = emptyList()
        pendingCloudPlaceKeys = emptySet()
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
            if (!entryRuleMemory.isManualCategory(entry.id)) {
                val category = entryRuleMemory.expenseCategory(entry.title)
                    ?: EntryClassifier.classifyExpense("${entry.title} ${entry.note}")
                if (category != "other" && category != entry.category) {
                    updates += entry.copy(category = category)
                    preview += MoreFeaturePreviewItem(
                        entry.id.toString(),
                        entry.title,
                        "标签：${categoryOf(entry.category).label} → ${categoryOf(category).label}"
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
        val updates = sourceEntries.asSequence()
            .filter { it.type == EntryType.EXPENSE && !entryRuleMemory.isManualCategory(it.id) }
            .mapNotNull { entry ->
                val learned = entryRuleMemory.expenseCategory(entry.title) ?: return@mapNotNull null
                entry.takeIf { learned != entry.category }?.copy(category = learned)
            }
            .toList()
        pendingMoreFeatureEntries = updates
        return updates.map {
            val previous = sourceEntries.first { current -> current.id == it.id }
            MoreFeaturePreviewItem(
                it.id.toString(),
                it.title,
                "${categoryOf(previous.category).label} → ${categoryOf(it.category).label}"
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

    fun deletePlace(place: Place) {
        database.deletePlace(place.id)
        places = database.allPlaces()
    }

    fun updatePreferences(value: AppPreferences) {
        preferences = value
        preferencesStore.save(value)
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
                withContext(Dispatchers.IO) { preview.entries.forEach(database::saveEntry) }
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
        billImportState = BillImportState.Preview(preview.copy(entries = shifted, requiresDate = false))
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

    fun shareBill(name: String, password: String, startDay: Long, endDay: Long) {
        if (sharedBillState is SharedBillState.Working) return
        val start = java.util.Calendar.getInstance().apply {
            timeInMillis = minOf(startDay, endDay)
            set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = java.util.Calendar.getInstance().apply {
            timeInMillis = maxOf(startDay, endDay)
            set(java.util.Calendar.HOUR_OF_DAY, 23); set(java.util.Calendar.MINUTE, 59); set(java.util.Calendar.SECOND, 59); set(java.util.Calendar.MILLISECOND, 999)
        }.timeInMillis
        val selected = entries.filter { it.timestamp in start..end }
        sharedBillState = SharedBillState.Working("正在加密并上传…")
        viewModelScope.launch {
            SharedBillManager.upload(name, password, selected).fold(
                onSuccess = { sharedBillState = SharedBillState.Success("共享账单已加密上传\n请把账单名称和密码分别告诉对方") },
                onFailure = { sharedBillState = SharedBillState.Error(it.message ?: "共享失败") }
            )
        }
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

    override fun onCleared() {
        database.close()
        super.onCleared()
    }
}

package icu.freefeng.singleentry.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import icu.freefeng.singleentry.data.AppPreferences
import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.LedgerEntry
import icu.freefeng.singleentry.data.Place
import icu.freefeng.singleentry.data.budgetForMonth
import icu.freefeng.singleentry.data.multiExpenseGroupCategory
import icu.freefeng.singleentry.data.multiExpenseGroupIdOfCategory
import icu.freefeng.singleentry.data.multiExpenseGroupOf
import icu.freefeng.singleentry.data.multiExpenseItemOf
import icu.freefeng.singleentry.ui.LocalLayoutScale
import icu.freefeng.singleentry.ui.GlassAlertDialog
import icu.freefeng.singleentry.ui.elasticVerticalOverscroll
import icu.freefeng.singleentry.ui.dateTitle
import icu.freefeng.singleentry.ui.formatMoney
import icu.freefeng.singleentry.ui.formatSignedMoney
import icu.freefeng.singleentry.ui.monthKey
import icu.freefeng.singleentry.ui.orderDailyLedgerEntries
import kotlinx.coroutines.launch
import java.util.Calendar

@Composable
fun TodayScreen(
    entries: List<LedgerEntry>,
    places: List<Place>,
    preferences: AppPreferences,
    onPreferencesChanged: (AppPreferences) -> Unit,
    onSave: (LedgerEntry) -> Unit,
    onAddPlace: (Place) -> Place,
    onDeleteEntries: (Set<Long>) -> Unit,
    onRestoreEntries: (List<LedgerEntry>) -> Unit,
    onClipboardTargetDayChanged: (Long?) -> Unit = {},
    requestedDay: Long? = null,
    onRequestedDayHandled: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showManager by remember { mutableStateOf(false) }
    var showMonthBooks by remember { mutableStateOf(false) }
    var showOtherLedger by remember { mutableStateOf(false) }
    var requestedArchiveMonth by remember { mutableStateOf<String?>(null) }
    var requestedManagerDay by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(requestedDay) {
        requestedDay?.let { day ->
            requestedArchiveMonth = null
            requestedManagerDay = day
            showManager = true
            onRequestedDayHandled()
        }
    }
    BackHandler(enabled = showManager) {
        requestedArchiveMonth = null
        requestedManagerDay = null
        onClipboardTargetDayChanged(null)
        showManager = false
    }
    AnimatedContent(
        targetState = showManager || requestedDay != null,
        modifier = modifier.fillMaxSize(),
        transitionSpec = {
            if (targetState && requestedDay != null) {
                EnterTransition.None togetherWith ExitTransition.None
            } else if (targetState) {
                (slideInHorizontally { it / 4 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 6 } + fadeOut())
            } else {
                (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith (slideOutHorizontally { it / 6 } + fadeOut())
            }
        },
        label = "today_manager_transition"
    ) { manager ->
        if (manager) {
            LedgerManagerScreen(
                entries = entries,
                places = places,
                preferences = preferences,
                onPreferencesChanged = onPreferencesChanged,
                onBack = {
                    requestedArchiveMonth = null
                    requestedManagerDay = null
                    onClipboardTargetDayChanged(null)
                    showManager = false
                },
                onSave = onSave,
                onAddPlace = onAddPlace,
                onDeleteEntries = onDeleteEntries,
                onRestoreEntries = onRestoreEntries,
                initialArchiveMonth = requestedArchiveMonth,
                initialDay = requestedManagerDay ?: requestedDay,
                onClipboardTargetDayChanged = onClipboardTargetDayChanged
            )
        } else {
            TodayHome(
                entries = entries,
                places = places,
                preferences = preferences,
                onPreferencesChanged = onPreferencesChanged,
                onOpenManager = { showManager = true },
                onOpenMonthBooks = { showMonthBooks = true },
                onSave = onSave,
                onAddPlace = onAddPlace,
                onDeleteEntries = onDeleteEntries,
                onRestoreEntries = onRestoreEntries
            )
        }
    }
    if (showMonthBooks) {
        MonthBooksDialog(
            months = entries.map { monthKey(it.timestamp) }.distinct().sortedDescending(),
            entries = entries,
            onDismiss = { showMonthBooks = false },
            onSelected = { month ->
                showMonthBooks = false
                requestedManagerDay = null
                requestedArchiveMonth = month
                showManager = true
            },
            onOtherSelected = {
                showMonthBooks = false
                showOtherLedger = true
            },
            onEntrySelected = { entry ->
                showMonthBooks = false
                requestedArchiveMonth = null
                requestedManagerDay = entry.timestamp
                showManager = true
            }
        )
    }
    if (showOtherLedger) {
        OtherLedgerDestination(onDismiss = { showOtherLedger = false })
    }
}

@Composable
private fun TodayHome(
    entries: List<LedgerEntry>,
    places: List<Place>,
    preferences: AppPreferences,
    onPreferencesChanged: (AppPreferences) -> Unit,
    onOpenManager: () -> Unit,
    onOpenMonthBooks: () -> Unit,
    onSave: (LedgerEntry) -> Unit,
    onAddPlace: (Place) -> Place,
    onDeleteEntries: (Set<Long>) -> Unit,
    onRestoreEntries: (List<LedgerEntry>) -> Unit
) {
    var showEditor by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<LedgerEntry?>(null) }
    var markingEntry by remember { mutableStateOf<LedgerEntry?>(null) }
    var selectedMergedGroupId by rememberSaveable { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    // Build all three summary periods in one pass. Calling Calendar-based date
    // predicates once per entry and once per card created thousands of Calendar
    // objects when the persisted ledger was first published. On the real device
    // that held the main thread long enough for the first bottom-bar tap to wait
    // in the input queue for more than a second.
    val ledgerSnapshot = remember(entries) { buildTodayLedgerSnapshot(entries) }
    val todayEntries = ledgerSnapshot.todayEntries
    val displayItems = remember(
        todayEntries,
        preferences.mergeSimilarStatistics,
        preferences.mergeExcludedEntryIds,
    ) {
        buildMergedLedgerDisplayItems(
            todayEntries,
            preferences.mergeSimilarStatistics,
            preferences.mergeExcludedEntryIds,
        )
    }
    val selectedMergedGroup = remember(displayItems, selectedMergedGroupId) {
        displayItems
            .filterIsInstance<MergedLedgerDisplayItem.Group>()
            .firstOrNull { it.value.key == selectedMergedGroupId }
            ?.value
    }
    val todayLabelParts = dateTitle().split(" ", limit = 2)
    val todayDate = todayLabelParts.firstOrNull().orEmpty()
    val todayWeekday = todayLabelParts.getOrNull(1).orEmpty()
    val haptics = LocalHapticFeedback.current
    val layoutScale = LocalLayoutScale.current

    LaunchedEffect(preferences.mergeSimilarStatistics, selectedMergedGroupId, selectedMergedGroup) {
        if (!preferences.mergeSimilarStatistics ||
            (selectedMergedGroupId != null && selectedMergedGroup == null)
        ) {
            selectedMergedGroupId = null
        }
    }
    BackHandler(enabled = selectedMergedGroupId != null) {
        selectedMergedGroupId = null
    }

    if (selectedMergedGroup != null) {
        MergedExpenseDetailScreen(
            group = selectedMergedGroup,
            preferences = preferences,
            onBack = { selectedMergedGroupId = null },
            onEntryClick = { entry ->
                editingEntry = entry
                showEditor = true
            },
            onMarkerClick = { entry -> markingEntry = entry },
            onRemoveFromMerge = { entry ->
                onPreferencesChanged(
                    preferences.copy(
                        mergeExcludedEntryIds = preferences.mergeExcludedEntryIds + entry.id,
                    )
                )
            },
            onDeleteSelected = { deleted ->
                onDeleteEntries(deleted.mapTo(mutableSetOf()) { it.id })
                scope.launch {
                    val message = if (deleted.size == 1) "已移入回收站" else "已移入回收站 ${deleted.size} 笔"
                    if (snackbarHostState.showRecycleBinUndo(message)) {
                        onRestoreEntries(deleted)
                    }
                }
            },
        )
        if (showEditor) {
            EntryEditorSheet(
                editing = editingEntry,
                places = places,
                recentEntries = entries,
                customEntryTimeEnabled = preferences.showSpecificTime && preferences.customEntryTimeEnabled,
                showRecentFrequent = preferences.showRecentFrequent,
                onAddPlace = onAddPlace,
                onDismiss = { showEditor = false; editingEntry = null },
                onSave = { entry ->
                    onSave(entry)
                    if (preferences.hapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    showEditor = false
                    editingEntry = null
                },
                onDelete = null,
            )
        }
        markingEntry?.let { entry ->
            if (entry.type == EntryType.EXPENSE) {
                CategoryPickerDialog(entry, preferences, { markingEntry = null }) { category, categories ->
                    onSave(entry.copy(
                        category = category,
                        multiLevelCategory = category.takeIf { preferences.multiLevelExpenseEnabled },
                        multiLevelCategories = categories ?: entry.multiLevelCategories,
                    ))
                    markingEntry = null
                }
            } else if (entry.type == EntryType.INCOME) {
                IncomeSourcePickerDialog(entry, preferences, { markingEntry = null }) { source ->
                    onSave(entry.copy(incomeSource = source))
                    markingEntry = null
                }
            }
        }
        return
    }

    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 18.dp * layoutScale,
                        top = 18.dp * layoutScale,
                        end = 18.dp * layoutScale,
                        bottom = 10.dp * layoutScale
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "single entry",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Column(
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenMonthBooks)
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(todayDate, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(todayWeekday, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .elasticVerticalOverscroll(reboundDampingRatio = 1f),
                // The page already has a custom edge displacement. Keeping the
                // LazyColumn's platform overscroll enabled makes both effects
                // settle after release, which looks like a second upward jump.
                overscrollEffect = null,
                contentPadding = PaddingValues(
                    start = 18.dp * layoutScale,
                    top = 2.dp * layoutScale,
                    end = 18.dp * layoutScale,
                    bottom = 130.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp * layoutScale)
            ) {
                item {
                    SummaryPager(
                        totals = ledgerSnapshot.summaryTotals,
                        preferences = preferences,
                        onClick = onOpenManager
                    )
                }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 7.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        "今日小账本",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text("${todayEntries.size} 笔", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                }
            }
            if (todayEntries.isEmpty()) {
                item { EmptyLedgerCard { editingEntry = null; showEditor = true } }
            } else {
                items(displayItems, key = { it.key }) { item ->
                    when (item) {
                        is MergedLedgerDisplayItem.Entry -> {
                            val entry = item.value
                            LedgerEntryRow(
                                entry = entry,
                                showSpecificTime = preferences.showSpecificTime,
                                hideMarkers = preferences.hideEntryMarkers,
                                onClick = { editingEntry = entry; showEditor = true },
                                onMarkerClick = if (preferences.hideEntryMarkers || entry.type == EntryType.NOTE) null else ({ markingEntry = entry }),
                                onSwipeDelete = {
                                    onDeleteEntries(setOf(entry.id))
                                    scope.launch {
                                        if (snackbarHostState.showRecycleBinUndo("已移入回收站")) {
                                            onRestoreEntries(listOf(entry))
                                        }
                                    }
                                }
                            )
                        }

                        is MergedLedgerDisplayItem.Group -> LedgerEntryRow(
                            entry = item.value.summaryEntry,
                            showSpecificTime = preferences.showSpecificTime,
                            hideMarkers = preferences.hideEntryMarkers,
                            onClick = { selectedMergedGroupId = item.value.key },
                            onMarkerClick = null,
                            onSwipeDelete = {
                                val deleted = item.value.entries
                                onDeleteEntries(deleted.mapTo(mutableSetOf()) { it.id })
                                scope.launch {
                                    if (snackbarHostState.showRecycleBinUndo("已移入回收站 ${deleted.size} 笔")) {
                                        onRestoreEntries(deleted)
                                    }
                                }
                            },
                        )
                    }
                }
            }
            }
        }
        FloatingActionButton(
            onClick = { editingEntry = null; showEditor = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 78.dp),
            shape = RoundedCornerShape(18.dp)
        ) { Icon(Icons.Rounded.Add, "记一笔") }
        LedgerSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 18.dp, end = 18.dp, bottom = 78.dp)
        )
    }

    if (showEditor) {
        EntryEditorSheet(
            editing = editingEntry,
            places = places,
            recentEntries = entries,
            customEntryTimeEnabled = preferences.showSpecificTime && preferences.customEntryTimeEnabled,
            showRecentFrequent = preferences.showRecentFrequent,
            onAddPlace = onAddPlace,
            onDismiss = { showEditor = false; editingEntry = null },
            onSave = { entry ->
                onSave(entry)
                if (preferences.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                showEditor = false
                editingEntry = null
            },
            onDelete = null
        )
    }
    markingEntry?.let { entry ->
        if (entry.type == EntryType.EXPENSE) {
            CategoryPickerDialog(entry, preferences, { markingEntry = null }) { category, categories ->
                onSave(entry.copy(
                    category = category,
                    multiLevelCategory = category.takeIf { preferences.multiLevelExpenseEnabled },
                    multiLevelCategories = categories ?: entry.multiLevelCategories
                ))
                markingEntry = null
            }
        } else if (entry.type == EntryType.INCOME) {
            IncomeSourcePickerDialog(entry, preferences, { markingEntry = null }) { source ->
                onSave(entry.copy(incomeSource = source)); markingEntry = null
            }
        }
    }
}

internal data class MergedExpenseGroup(
    val groupId: String,
    val label: String,
    val entries: List<LedgerEntry>,
    val key: String = "category:$groupId",
    val merchantName: String? = null,
) {
    /**
     * A merged first-level group should still look like its shared leaf when
     * every real entry has exactly the same second-level tag.  For example,
     * several subway entries remain visually identifiable as “地铁”; only a
     * mixture of different travel tags falls back to “出行旅游”.
     */
    private val sharedSecondaryCategory: String?
        get() {
            val entryCategories = entries.map { it.secondaryExpenseItemIds(groupId) }
            val candidate = entryCategories.firstOrNull()?.singleOrNull() ?: return null
            return candidate.takeIf { expected ->
                entryCategories.all { it.size == 1 && expected in it }
            }
        }

    val summaryEntry: LedgerEntry
        get() {
            val groupCategory = multiExpenseGroupCategory(groupId)
            val displayCategory = sharedSecondaryCategory ?: groupCategory
            val displayLabel = merchantName ?: multiExpenseItemOf(displayCategory)?.label ?: label
            return LedgerEntry(
                id = -10_000_000_000L - groupId.hashCode().toLong(),
                title = displayLabel,
                amountCents = entries.sumOf { it.amountCents },
                type = EntryType.EXPENSE,
                category = displayCategory,
                placeName = "${entries.size} 笔账单",
                timestamp = entries.maxOfOrNull { it.timestamp } ?: System.currentTimeMillis(),
                multiLevelCategory = displayCategory,
                multiLevelCategories = listOf(displayCategory),
            )
        }
}

internal sealed class MergedLedgerDisplayItem(val key: String) {
    class Entry(val value: LedgerEntry) : MergedLedgerDisplayItem("entry_${value.id}")
    class Group(val value: MergedExpenseGroup) : MergedLedgerDisplayItem("group_${value.key}")
}

internal fun LedgerEntry.secondaryExpenseGroupId(): String? {
    if (type != EntryType.EXPENSE) return null
    val categoryIds = buildList {
        add(category)
        multiLevelCategory?.let(::add)
        addAll(multiLevelCategories)
    }
    categoryIds.forEach { categoryId ->
        multiExpenseItemOf(categoryId)?.let { return it.groupId }
        multiExpenseGroupIdOfCategory(categoryId)?.let { return it }
    }
    return null
}

private fun LedgerEntry.secondaryExpenseItemIds(groupId: String): Set<String> = buildSet {
    sequenceOf(category, multiLevelCategory)
        .filterNotNull()
        .plus(multiLevelCategories.asSequence())
        .mapNotNull(::multiExpenseItemOf)
        .filter { it.groupId == groupId }
        .forEach { add(it.id) }
}

internal fun buildMergedLedgerDisplayItems(
    entries: List<LedgerEntry>,
    enabled: Boolean,
    excludedEntryIds: Set<Long> = emptySet(),
): List<MergedLedgerDisplayItem> {
    if (!enabled) return entries.map(MergedLedgerDisplayItem::Entry)
    val mergeableEntries = entries.filterNot { it.id in excludedEntryIds }

    val merchantCandidates = mergeableEntries.mapNotNull { entry ->
        val groupId = entry.secondaryExpenseGroupId() ?: return@mapNotNull null
        val merchantName = entry.placeName?.trim()?.takeIf(String::isNotEmpty) ?: return@mapNotNull null
        if (groupId !in merchantMergeExpenseGroups) return@mapNotNull null
        MerchantMergeKey(groupId, merchantName.merchantMergeIdentity()) to entry
    }
    val merchantGroups = merchantCandidates
        .groupBy(keySelector = { it.first }, valueTransform = { it.second })
        .filterValues { it.size > 1 }
    val merchantEntryKeys = buildMap<Long, MerchantMergeKey> {
        merchantGroups.forEach { (key, groupEntries) ->
            groupEntries.forEach { entry -> put(entry.id, key) }
        }
    }
    val categoryGroups = mergeableEntries
        .filterNot { it.id in merchantEntryKeys }
        .mapNotNull { entry -> entry.secondaryExpenseGroupId()?.let { it to entry } }
        .groupBy(keySelector = { it.first }, valueTransform = { it.second })
        .filterValues { it.size > 1 }
    val grouped = buildMap<String, MergedExpenseGroup> {
        merchantGroups.forEach { (merchantKey, groupEntries) ->
            val merchantName = groupEntries.firstNotNullOf { it.placeName?.trim()?.takeIf(String::isNotEmpty) }
            val key = merchantKey.asDisplayKey()
            put(key, MergedExpenseGroup(
                groupId = merchantKey.groupId,
                label = merchantName,
                entries = groupEntries,
                key = key,
                merchantName = merchantName,
            ))
        }
        categoryGroups.forEach { (groupId, groupEntries) ->
            val key = "category:$groupId"
            put(key, MergedExpenseGroup(
                groupId = groupId,
                label = multiExpenseGroupOf(groupId)?.label ?: groupEntries.first().category,
                entries = groupEntries,
                key = key,
            ))
        }
    }
    if (grouped.isEmpty()) return entries.map(MergedLedgerDisplayItem::Entry)

    val entryGroupKeys = buildMap<Long, String> {
        merchantEntryKeys.forEach { (entryId, merchantKey) -> put(entryId, merchantKey.asDisplayKey()) }
        categoryGroups.forEach { (groupId, groupEntries) ->
            groupEntries.forEach { entry -> put(entry.id, "category:$groupId") }
        }
    }
    val emittedGroups = mutableSetOf<String>()
    return buildList {
        entries.forEach { entry ->
            val groupKey = entryGroupKeys[entry.id]
            val group = groupKey?.let(grouped::get)
            if (groupKey == null || group == null) {
                add(MergedLedgerDisplayItem.Entry(entry))
            } else if (emittedGroups.add(groupKey)) {
                add(MergedLedgerDisplayItem.Group(group))
            }
        }
    }
}

private val merchantMergeExpenseGroups = setOf("meals", "drinks")

private data class MerchantMergeKey(val groupId: String, val identity: String) {
    fun asDisplayKey(): String = "merchant:$groupId:$identity"
}

private fun String.merchantMergeIdentity(): String = lowercase()
    .replace(Regex("[\\s·•・—_()（）]+"), "")

@Composable
internal fun MergedExpenseDetailScreen(
    group: MergedExpenseGroup,
    preferences: AppPreferences,
    onBack: () -> Unit,
    onEntryClick: (LedgerEntry) -> Unit,
    onMarkerClick: (LedgerEntry) -> Unit,
    onRemoveFromMerge: (LedgerEntry) -> Unit,
    onDeleteSelected: (List<LedgerEntry>) -> Unit,
) {
    val layoutScale = LocalLayoutScale.current
    val haptics = LocalHapticFeedback.current
    var selectionMode by rememberSaveable(group.key) { mutableStateOf(false) }
    var selectedIds by rememberSaveable(group.key) { mutableStateOf(emptySet<Long>()) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    BackHandler(enabled = selectionMode) {
        selectionMode = false
        selectedIds = emptySet()
    }
    LaunchedEffect(group.entries) {
        selectedIds = selectedIds.intersect(group.entries.mapTo(mutableSetOf()) { it.id })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = {
                if (selectionMode) {
                    selectionMode = false
                    selectedIds = emptySet()
                } else {
                    onBack()
                }
            }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
            }
            Column(Modifier.weight(1f).padding(start = 4.dp)) {
                Text(
                    if (selectionMode) "已选择 ${selectedIds.size} 笔" else group.label,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                if (!selectionMode) {
                    Text(
                        "共 ${group.entries.size} 笔 · 支出 ¥${formatMoney(group.entries.sumOf { it.amountCents })}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (selectionMode) {
                TextButton(
                    enabled = selectedIds.isNotEmpty(),
                    onClick = { showDeleteConfirm = true },
                ) {
                    Text(
                        "删除",
                        color = if (selectedIds.isNotEmpty()) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.outline,
                    )
                }
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 18.dp * layoutScale,
                top = 8.dp,
                end = 18.dp * layoutScale,
                bottom = 130.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp * layoutScale),
        ) {
            items(group.entries, key = { it.id }) { entry ->
                LedgerEntryRow(
                    entry = entry,
                    selected = entry.id in selectedIds,
                    selectionMode = selectionMode,
                    showSpecificTime = preferences.showSpecificTime,
                    hideMarkers = preferences.hideEntryMarkers,
                    onClick = {
                        if (selectionMode) {
                            selectedIds = if (entry.id in selectedIds) selectedIds - entry.id
                            else selectedIds + entry.id
                        } else {
                            onEntryClick(entry)
                        }
                    },
                    onMarkerClick = if (selectionMode) null else ({ onMarkerClick(entry) }),
                    onLongClick = {
                        if (preferences.hapticsEnabled) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        selectionMode = true
                        selectedIds = selectedIds + entry.id
                    },
                    onSwipeDelete = if (selectionMode) null else ({ onRemoveFromMerge(entry) }),
                    swipeActionLabel = "移除",
                    swipeActionIsDestructive = false,
                )
            }
        }
    }

    if (showDeleteConfirm) {
        GlassAlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("删除选中的 ${selectedIds.size} 笔？") },
            text = { Text("账单会移入回收站，并保留 24 小时。") },
            confirmButton = {
                TextButton(onClick = {
                    val deleted = group.entries.filter { it.id in selectedIds }
                    showDeleteConfirm = false
                    selectionMode = false
                    selectedIds = emptySet()
                    onDeleteSelected(deleted)
                }) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("取消") }
            },
        )
    }
}

private data class SummaryTotals(val expenseCents: Long, val incomeCents: Long)

private data class TodayLedgerSnapshot(
    val todayEntries: List<LedgerEntry>,
    val summaryTotals: List<SummaryTotals>,
)

private fun buildTodayLedgerSnapshot(
    entries: List<LedgerEntry>,
    nowMillis: Long = System.currentTimeMillis(),
): TodayLedgerSnapshot {
    val now = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val dayStart = (now.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val nextDayStart = (dayStart.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
    val weekStart = (dayStart.clone() as Calendar).apply {
        firstDayOfWeek = Calendar.MONDAY
        set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
    }
    val nextWeekStart = (weekStart.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 7) }
    val monthStart = (dayStart.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
    val nextMonthStart = (monthStart.clone() as Calendar).apply { add(Calendar.MONTH, 1) }

    val periodStarts = longArrayOf(dayStart.timeInMillis, weekStart.timeInMillis, monthStart.timeInMillis)
    val periodEnds = longArrayOf(nextDayStart.timeInMillis, nextWeekStart.timeInMillis, nextMonthStart.timeInMillis)
    val expenses = LongArray(3)
    val incomes = LongArray(3)
    val today = ArrayList<LedgerEntry>()

    entries.forEach { entry ->
        if (entry.timestamp in periodStarts[0] until periodEnds[0]) today += entry
        for (period in 0..2) {
            if (entry.timestamp !in periodStarts[period] until periodEnds[period]) continue
            when (entry.type) {
                EntryType.EXPENSE -> expenses[period] += entry.amountCents
                EntryType.INCOME -> incomes[period] += entry.amountCents
                EntryType.NOTE -> Unit
            }
        }
    }

    return TodayLedgerSnapshot(
        todayEntries = orderDailyLedgerEntries(today),
        summaryTotals = List(3) { SummaryTotals(expenses[it], incomes[it]) },
    )
}

@Composable
private fun SummaryPager(totals: List<SummaryTotals>, preferences: AppPreferences, onClick: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val titles = listOf("今日支出", "本周支出", "本月支出")
    HorizontalPager(
        state = pagerState,
        modifier = Modifier.height(150.dp),
        pageSpacing = 10.dp
    ) { page ->
            val expense = totals[page].expenseCents
            val income = totals[page].incomeCents
            val balance = income - expense
            Card(
                modifier = Modifier.fillMaxSize().clickable(onClick = onClick),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(Modifier.fillMaxSize().padding(horizontal = 19.dp, vertical = 16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Icon(
                            Icons.Rounded.BarChart,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            titles[page],
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        "¥ ${formatMoney(expense)}",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1
                    )
                    Spacer(Modifier.weight(1f))
                    if (preferences.showIncomeInSummary) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("收入 ¥${formatMoney(income)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.74f))
                            Text("结余 ${formatSignedMoney(balance)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f), fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (page == 2) {
                        val budget = (preferences.budgetForMonth(monthKey(System.currentTimeMillis())).expenseBudget * 100)
                            .toLong()
                            .coerceAtLeast(1)
                        LinearProgressIndicator(
                            progress = { (expense.toFloat() / budget).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        )
                    }
                }
            }
    }
}

@Composable
private fun EmptyLedgerCard(onAdd: () -> Unit) {
    Card(
        onClick = onAdd,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f),
        shape = RoundedCornerShape(21.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("📝", style = MaterialTheme.typography.headlineMedium)
            Text("从今天的第一笔开始", fontWeight = FontWeight.Bold)
        }
    }
}

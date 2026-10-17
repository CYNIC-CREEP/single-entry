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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import icu.freefeng.singleentry.data.AppPreferences
import icu.freefeng.singleentry.data.HomeBudgetSummary
import icu.freefeng.singleentry.data.buildHomeOverviewSnapshot
import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.LedgerEntry
import icu.freefeng.singleentry.data.Place
import icu.freefeng.singleentry.data.budgetForMonth
import icu.freefeng.singleentry.data.multiExpenseGroupCategory
import icu.freefeng.singleentry.data.multiExpenseGroupIdOfCategory
import icu.freefeng.singleentry.data.multiExpenseGroupOf
import icu.freefeng.singleentry.data.multiExpenseItemOf
import icu.freefeng.singleentry.ui.LocalLayoutScale
import icu.freefeng.singleentry.ui.HomeOverviewLayout
import icu.freefeng.singleentry.ui.HomePageSettleSpec
import icu.freefeng.singleentry.ui.switchHomePage
import icu.freefeng.singleentry.ui.GlassAlertDialog
import icu.freefeng.singleentry.ui.elasticVerticalOverscroll
import icu.freefeng.singleentry.ui.dateTitle
import icu.freefeng.singleentry.ui.formatMoney
import icu.freefeng.singleentry.ui.monthKey
import kotlinx.coroutines.launch
import java.time.YearMonth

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
    modifier: Modifier = Modifier,
    isActive: Boolean = true
) {
    var showManager by remember { mutableStateOf(false) }
    var showBudget by rememberSaveable { mutableStateOf(false) }
    var showAssistantSettings by rememberSaveable { mutableStateOf(false) }
    val homePager = rememberPagerState(pageCount = { 2 })
    val pageScope = rememberCoroutineScope()
    var showMonthBooks by remember { mutableStateOf(false) }
    var showOtherLedger by remember { mutableStateOf(false) }
    var requestedArchiveMonth by remember { mutableStateOf<String?>(null) }
    var requestedManagerDay by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(requestedDay) {
        requestedDay?.let { day ->
            showBudget = false
            showAssistantSettings = false
            homePager.requestScrollToPage(0)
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
    BackHandler(enabled = !showManager && homePager.currentPage == 1) {
        pageScope.launch { homePager.switchHomePage(0) }
    }
    if (showAssistantSettings) {
        AssistantSettingsScreen { showAssistantSettings = false }
        return
    }
    if (showBudget) {
        BackHandler { showBudget = false }
        BudgetManagementScreen(entries, preferences, { showBudget = false }, onPreferencesChanged)
        return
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
            VerticalPager(
                state = homePager,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 0,
                overscrollEffect = null,
                flingBehavior = PagerDefaults.flingBehavior(
                    state = homePager,
                    snapPositionalThreshold = 0.22f,
                    snapAnimationSpec = HomePageSettleSpec
                )
            ) { page ->
                if (page == 0) TodayHome(
                    entries = entries,
                    places = places,
                    preferences = preferences,
                    onOpenManager = { showManager = true },
                    onOpenMonthBooks = { showMonthBooks = true },
                    onOpenBudget = { showBudget = true },
                    onOpenAssistant = { pageScope.launch { homePager.switchHomePage(1) } },
                    onSave = onSave,
                    onAddPlace = onAddPlace,
                    onDeleteEntries = onDeleteEntries,
                    onRestoreEntries = onRestoreEntries
                )
                else LedgerAssistantScreen(
                    entries = entries,
                    preferences = preferences,
                    onConfigure = { showAssistantSettings = true },
                    onBackToOverview = { pageScope.launch { homePager.switchHomePage(0) } },
                    isVisible = isActive && homePager.settledPage == 1 && !homePager.isScrollInProgress
                )
            }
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
    onOpenManager: () -> Unit,
    onOpenMonthBooks: () -> Unit,
    onOpenBudget: () -> Unit,
    onOpenAssistant: () -> Unit,
    onSave: (LedgerEntry) -> Unit,
    onAddPlace: (Place) -> Place,
    onDeleteEntries: (Set<Long>) -> Unit,
    onRestoreEntries: (List<LedgerEntry>) -> Unit
) {
    var showEditor by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<LedgerEntry?>(null) }
    var markingEntry by remember { mutableStateOf<LedgerEntry?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val referenceTime = rememberHomeReferenceTime()
    val snapshot = remember(entries, referenceTime) { buildHomeOverviewSnapshot(entries, referenceTime) }
    val previewEntries = remember(snapshot) { snapshot.previewEntries }
    val todayLabelParts = dateTitle(referenceTime).split(" ", limit = 2)
    val haptics = LocalHapticFeedback.current
    val layoutScale = LocalLayoutScale.current
    val navigationInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        icu.freefeng.singleentry.ui.ScrollEdgeLayout(Modifier.fillMaxSize(), topBar = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(
                    start = 18.dp * layoutScale, top = 18.dp * layoutScale,
                    end = 12.dp * layoutScale, bottom = 10.dp * layoutScale
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "single entry", style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        todayLabelParts.joinToString(" · "), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onOpenMonthBooks) { Text("账单", fontWeight = FontWeight.SemiBold) }
            }
        }) { topInset ->
            HomeOverviewLayout(
                contentPadding = PaddingValues(
                    start = 18.dp * layoutScale, top = topInset + 2.dp * layoutScale,
                    end = 18.dp * layoutScale, bottom = navigationInset + 72.dp
                ),
                spacing = 14.dp * layoutScale,
                minimumFooterHeight = 72.dp * layoutScale,
                footer = {
                    TextButton(onClick = onOpenAssistant) {
                        Text("上滑 · 智能助手", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            ) {
                    HomeSpendingCard(snapshot, preferences.showIncomeInSummary, onOpenManager)
                    val budget = preferences.budgetForMonth(YearMonth.from(snapshot.day)).expenseBudget
                    HomeBudgetCard(
                        summary = HomeBudgetSummary(
                            budgetCents = if (budget.isFinite()) (budget * 100).toLong().coerceAtLeast(0L) else 0L,
                            spentCents = snapshot.monthExpenseCents
                        ),
                        onOpenBudget = onOpenBudget
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("今日账目", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${snapshot.transactionCount} 笔收支 · 最近三笔",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = onOpenManager) { Text("查看全部") }
                            }
                            if (previewEntries.isEmpty()) {
                                TextButton(onClick = { editingEntry = null; showEditor = true }) {
                                    Text("从今天的第一笔开始")
                                }
                            }
                            previewEntries.forEach { entry ->
                                key(entry.id) {
                                    LedgerEntryRow(
                                        entry = entry,
                                        showSpecificTime = preferences.showSpecificTime,
                                        hideMarkers = preferences.hideEntryMarkers,
                                        onClick = { editingEntry = entry; showEditor = true },
                                        onMarkerClick = if (preferences.hideEntryMarkers || entry.type == EntryType.NOTE) null
                                            else ({ markingEntry = entry }),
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
                            }
                        }
                    }
            }
        }
        FloatingActionButton(
            onClick = { editingEntry = null; showEditor = true },
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding()
                .padding(end = 20.dp, bottom = 78.dp).size(60.dp)
                .semantics { contentDescription = "记一笔" },
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Text("记", fontSize = 24.sp, fontWeight = FontWeight.Medium)
        }
        LedgerSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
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

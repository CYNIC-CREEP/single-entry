package icu.freefeng.singleentry.ui.screens

import icu.freefeng.singleentry.ui.SubpageBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import icu.freefeng.singleentry.ui.ledgerModuleShadow
import icu.freefeng.singleentry.ui.ledgerPagePadding
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import icu.freefeng.singleentry.data.AppPreferences
import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.LedgerEntry
import icu.freefeng.singleentry.data.Place
import icu.freefeng.singleentry.data.PlaceCatalog
import icu.freefeng.singleentry.data.PlaceKind
import icu.freefeng.singleentry.data.markerLabelOf
import icu.freefeng.singleentry.data.isMultiLevelDiningExpense
import icu.freefeng.singleentry.data.isMultiLevelShoppingExpense
import icu.freefeng.singleentry.data.withMultiExpenseTags
import icu.freefeng.singleentry.ui.dayOfMonthLabel
import icu.freefeng.singleentry.ui.formatMoney
import icu.freefeng.singleentry.ui.formatSignedMoney
import icu.freefeng.singleentry.ui.fullDayLabel
import icu.freefeng.singleentry.ui.GlassAlertDialog
import icu.freefeng.singleentry.ui.DialogSectionSpacing
import icu.freefeng.singleentry.ui.GlassDialogWindowEffect
import icu.freefeng.singleentry.ui.glassDialogContainerColor
import icu.freefeng.singleentry.ui.LedgerControlShape
import icu.freefeng.singleentry.ui.isSameDay
import icu.freefeng.singleentry.ui.monthBookLabel
import icu.freefeng.singleentry.ui.monthKey
import icu.freefeng.singleentry.ui.monthTitle
import icu.freefeng.singleentry.ui.orderDailyLedgerEntries
import icu.freefeng.singleentry.ui.moveDay
import icu.freefeng.singleentry.ui.relativeDayLabel
import icu.freefeng.singleentry.ui.timeOnDay
import icu.freefeng.singleentry.ui.elasticVerticalOverscroll
import icu.freefeng.singleentry.ui.glassDialogFieldColors
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerManagerScreen(
    entries: List<LedgerEntry>,
    places: List<Place>,
    preferences: AppPreferences,
    onPreferencesChanged: (AppPreferences) -> Unit,
    onBack: () -> Unit,
    onSave: (LedgerEntry) -> Long,
    onAddPlace: (Place) -> Place,
    onDeleteEntries: (Set<Long>) -> Unit,
    onRestoreEntries: (List<LedgerEntry>) -> Unit,
    initialArchiveMonth: String? = null,
    initialDay: Long? = null,
    onClipboardTargetDayChanged: (Long?) -> Unit = {}
) {
    var archiveMonth by rememberSaveable(initialArchiveMonth) { mutableStateOf(initialArchiveMonth) }
    var selectionMode by rememberSaveable { mutableStateOf(false) }
    var selectedIds by rememberSaveable { mutableStateOf(emptySet<Long>()) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var selectedMergedGroupId by rememberSaveable { mutableStateOf<String?>(null) }
    val closeArchive: () -> Unit = {
        if (initialArchiveMonth != null) onBack() else archiveMonth = null
    }
    SubpageBackHandler {
        when {
            selectedMergedGroupId != null -> selectedMergedGroupId = null
            selectionMode -> { selectionMode = false; selectedIds = emptySet() }
            archiveMonth != null -> closeArchive()
            else -> onBack()
        }
    }

    archiveMonth?.let { key ->
        LaunchedEffect(key) { onClipboardTargetDayChanged(null) }
        MonthlyArchiveScreen(
            month = key,
            entries = entries.filter { monthKey(it.timestamp) == key },
            places = places,
            preferences = preferences,
            onBack = closeArchive,
            onSave = { onSave(it) },
            onAddPlace = onAddPlace,
            onDeleteEntries = onDeleteEntries,
            onRestoreEntries = onRestoreEntries
        )
        return
    }

    val today = remember { startOfLocalDay(System.currentTimeMillis()) }
    val todayPage = 10_000
    val requestedPage = remember(initialDay, today) {
        val targetDay = startOfLocalDay(initialDay ?: today)
        val todayDate = Instant.ofEpochMilli(today).atZone(ZoneId.systemDefault()).toLocalDate()
        val targetDate = Instant.ofEpochMilli(targetDay).atZone(ZoneId.systemDefault()).toLocalDate()
        (todayPage + ChronoUnit.DAYS.between(todayDate, targetDate).toInt()).coerceIn(0, todayPage)
    }
    val dayPager = rememberPagerState(initialPage = requestedPage, pageCount = { todayPage + 1 })
    LaunchedEffect(requestedPage) {
        if (dayPager.currentPage != requestedPage) dayPager.scrollToPage(requestedPage)
    }
    val selectedDay = remember(dayPager.currentPage, today) { moveDay(today, dayPager.currentPage - todayPage) }
    LaunchedEffect(selectedDay) {
        onClipboardTargetDayChanged(selectedDay)
    }
    DisposableEffect(Unit) {
        onDispose { onClipboardTargetDayChanged(null) }
    }
    var editing by remember { mutableStateOf<LedgerEntry?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var markingEntry by remember { mutableStateOf<LedgerEntry?>(null) }
    val arrival = rememberLedgerRowArrival()
    var showDatePicker by remember { mutableStateOf(false) }
    val dayEntries = remember(entries, selectedDay) {
        orderDailyLedgerEntries(entries.filter { isSameDay(it.timestamp, selectedDay) })
    }
    val dayDisplayItems = remember(
        dayEntries,
        preferences.mergeSimilarStatistics,
        preferences.mergeExcludedEntryIds,
    ) {
        buildMergedLedgerDisplayItems(
            dayEntries,
            preferences.mergeSimilarStatistics,
            preferences.mergeExcludedEntryIds,
        )
    }
    val selectedMergedGroup = remember(dayDisplayItems, selectedMergedGroupId) {
        dayDisplayItems
            .filterIsInstance<MergedLedgerDisplayItem.Group>()
            .firstOrNull { it.value.key == selectedMergedGroupId }
            ?.value
    }
    val expense = dayEntries.filter { it.type == EntryType.EXPENSE }.sumOf { it.amountCents }
    val income = dayEntries.filter { it.type == EntryType.INCOME }.sumOf { it.amountCents }
    val haptics = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(preferences.mergeSimilarStatistics, selectedMergedGroupId, selectedMergedGroup) {
        if (!preferences.mergeSimilarStatistics ||
            (selectedMergedGroupId != null && selectedMergedGroup == null)
        ) {
            selectedMergedGroupId = null
        }
    }

    Box(Modifier.fillMaxSize()) {
        if (selectedMergedGroup != null) {
            MergedExpenseDetailScreen(
                group = selectedMergedGroup,
                preferences = preferences,
                onBack = { selectedMergedGroupId = null },
                onEntryClick = { entry -> editing = entry; showEditor = true },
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
            LedgerSnackbarHost(
                snackbarHostState,
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 18.dp, end = 18.dp, bottom = 82.dp),
            )
        } else {
            Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
            TopAppBar(
                title = { Text(if (selectionMode) "已选择 ${selectedIds.size} 笔" else "每日账目", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = {
                        if (selectionMode) { selectionMode = false; selectedIds = emptySet() } else onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回")
                    }
                },
                actions = {
                    if (selectionMode) {
                        TextButton(enabled = selectedIds.isNotEmpty(), onClick = { showDeleteConfirm = true }) {
                            Text("删除", color = if (selectedIds.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline)
                        }
                    } else {
                        TextButton(onClick = {
                            if (dayPager.currentPage != todayPage) {
                                scope.launch { dayPager.animateScrollToPage(todayPage) }
                            }
                        }) {
                            Text(relativeDayLabel(selectedDay))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background
                )
            )
            }
        ) { padding ->
          LedgerActionViewport(
            modifier = Modifier.padding(padding),
            action = if (selectionMode) null else {
                { LedgerRecordAction(onClick = { editing = null; showEditor = true }) }
            }
          ) { viewport, bottomClearance ->
           Box(viewport) {
            HorizontalPager(
                state = dayPager,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 1,
                userScrollEnabled = !selectionMode,
                key = { it }
            ) { page ->
            val pageDay = remember(page, today) { moveDay(today, page - todayPage) }
            val pageEntries = remember(entries, pageDay) {
                orderDailyLedgerEntries(entries.filter { isSameDay(it.timestamp, pageDay) })
            }
            val weeklySummary = remember(entries, pageDay) {
                weeklySummaryForSunday(entries, pageDay)
            }
                DayLedgerPage(
                day = pageDay,
                bottomClearance = bottomClearance,
                newEntryId = arrival.id,
                entries = pageEntries,
                weeklySummary = weeklySummary,
                selectedIds = selectedIds,
                selectionMode = selectionMode,
                showSpecificTime = preferences.showSpecificTime,
                hideMarkers = preferences.hideEntryMarkers,
                mergeSimilarStatistics = preferences.mergeSimilarStatistics,
                mergeExcludedEntryIds = preferences.mergeExcludedEntryIds,
                onChooseDate = { showDatePicker = true },
                onEdit = { editing = it; showEditor = true },
                onOpenMergedGroup = { selectedMergedGroupId = it.key },
                onMark = { markingEntry = it },
                onToggle = { toggledEntries ->
                    val ids = toggledEntries.mapTo(mutableSetOf()) { it.id }
                    selectedIds = if (ids.all(selectedIds::contains)) selectedIds - ids else selectedIds + ids
                },
                onLongClick = { longPressedEntries ->
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    selectionMode = true
                    selectedIds = selectedIds + longPressedEntries.map { it.id }
                },
                onSwipeDelete = { deletedEntries ->
                    onDeleteEntries(deletedEntries.mapTo(mutableSetOf()) { it.id })
                    scope.launch {
                        val message = if (deletedEntries.size == 1) "已移入回收站" else "已移入回收站 ${deletedEntries.size} 笔"
                        if (snackbarHostState.showRecycleBinUndo(message)) {
                            onRestoreEntries(deletedEntries)
                        }
                    }
                }
                )
            }
            LedgerSnackbarHost(
                snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .padding(start = 18.dp, end = 18.dp, bottom = bottomClearance + 8.dp)
            )
           }
          }
        }
        }
    }

    if (showDatePicker) {
        RoundedDatePickerDialog(
            selectedDay = selectedDay,
            onDismiss = { showDatePicker = false },
            maximumDay = today,
            onSelected = { chosen ->
                showDatePicker = false
                selectionMode = false
                selectedIds = emptySet()
                val page = (todayPage + dayDifference(today, chosen)).coerceIn(0, todayPage)
                scope.launch { dayPager.animateScrollToPage(page) }
            }
        )
    }
    if (showDeleteConfirm) {
        GlassAlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("删除选中的 ${selectedIds.size} 笔？") },
            text = { Text("今日备注也会在选中时一起移入回收站，并保留 24 小时。") },
            confirmButton = {
                TextButton(onClick = {
                    val deleted = dayEntries.filter { it.id in selectedIds }
                    onDeleteEntries(selectedIds)
                    selectedIds = emptySet()
                    selectionMode = false
                    showDeleteConfirm = false
                    scope.launch {
                        if (snackbarHostState.showRecycleBinUndo("已移入回收站 ${deleted.size} 笔")) {
                            onRestoreEntries(deleted)
                        }
                    }
                }) { Text("确认删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("取消") } }
        )
    }
    if (showEditor) {
        EntryEditorSheet(
            editing = editing,
            places = places,
            recentEntries = entries,
            initialTimestamp = timeOnDay(selectedDay),
            customEntryTimeEnabled = preferences.showSpecificTime && preferences.customEntryTimeEnabled,
            showRecentFrequent = preferences.showRecentFrequent,
            onAddPlace = onAddPlace,
            onDismiss = { showEditor = false; editing = null },
            onSave = {
                val savedId = onSave(it)
                if (it.id == 0L && it.type != EntryType.NOTE) arrival.mark(savedId)
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                showEditor = false
                editing = null
            },
            onDelete = null
        )
    }
    markingEntry?.let { entry ->
        if (entry.type == EntryType.EXPENSE) {
            CategoryPickerDialog(entry, preferences, { markingEntry = null }) { category, categories ->
                onSave(entry.copy(
                    category = category,
                    multiLevelCategory = category,
                    multiLevelCategories = categories
                ))
                markingEntry = null
            }
        } else if (entry.type == EntryType.INCOME) {
            IncomeSourcePickerDialog(entry, { markingEntry = null }) { source ->
                onSave(entry.copy(incomeSource = source)); markingEntry = null
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoundedDatePickerDialog(
    selectedDay: Long,
    onDismiss: () -> Unit,
    maximumDay: Long = System.currentTimeMillis(),
    onSelected: (Long) -> Unit
) {
    val latest = remember(maximumDay) { endOfLocalDay(maximumDay) }
    val state = rememberDatePickerState(
        initialSelectedDateMillis = selectedDay.coerceAtMost(latest),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= latest
        }
    )
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GlassDialogWindowEffect(dimBackground = true)
        Box(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
          Card(
            modifier = Modifier.fillMaxWidth().widthIn(max = 360.dp),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = glassDialogContainerColor())
          ) {
            Column(Modifier.padding(bottom = 8.dp)) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(DialogSectionSpacing),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    val preview = state.selectedDateMillis ?: selectedDay
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(dailyDateLabel(preview), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                        Text(weekdayLabel(preview), color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.74f))
                    }
                }
                DatePicker(
                    state = state,
                    modifier = Modifier.fillMaxWidth().height(365.dp),
                    colors = DatePickerDefaults.colors(containerColor = glassDialogContainerColor()),
                    showModeToggle = false,
                    title = null,
                    headline = null
                )
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, top = DialogSectionSpacing, end = 16.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Surface(
                        shape = LedgerControlShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                    ) { TextButton(onClick = onDismiss) { Text("取消") } }
                    androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = LedgerControlShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.74f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                    ) {
                        TextButton(onClick = { state.selectedDateMillis?.takeIf { it <= latest }?.let(onSelected) }) { Text("确定") }
                    }
                }
            }
          }
        }
    }
}

private val DayLedgerSpacing = 10.dp

/** LazyColumn has already excluded the floating action and dock via its content padding. */
internal object EmptyDayLedgerArrangement : Arrangement.Vertical {
    override val spacing = DayLedgerSpacing

    override fun Density.arrange(totalSize: Int, sizes: IntArray, outPositions: IntArray) {
        val gap = spacing.roundToPx()
        var top = 0
        sizes.forEachIndexed { index, height ->
            // Keep the day, optional week and ledger heading in place. Only the hint moves.
            if (index == sizes.lastIndex) top += (totalSize - top - height).coerceAtLeast(0) / 2
            outPositions[index] = top
            top += height + gap
        }
    }
}

@Composable
private fun DayLedgerPage(
    day: Long,
    bottomClearance: Dp,
    newEntryId: Long?,
    entries: List<LedgerEntry>,
    weeklySummary: WeeklySummary?,
    selectedIds: Set<Long>,
    selectionMode: Boolean,
    showSpecificTime: Boolean,
    hideMarkers: Boolean,
    mergeSimilarStatistics: Boolean,
    mergeExcludedEntryIds: Set<Long>,
    onChooseDate: () -> Unit,
    onEdit: (LedgerEntry) -> Unit,
    onOpenMergedGroup: (MergedExpenseGroup) -> Unit,
    onMark: (LedgerEntry) -> Unit,
    onToggle: (List<LedgerEntry>) -> Unit,
    onLongClick: (List<LedgerEntry>) -> Unit,
    onSwipeDelete: (List<LedgerEntry>) -> Unit
) {
    val expense = remember(entries) { entries.sumOf { if (it.type == EntryType.EXPENSE) it.amountCents else 0L } }
    val income = remember(entries) { entries.sumOf { if (it.type == EntryType.INCOME) it.amountCents else 0L } }
    val displayItems = remember(entries, mergeSimilarStatistics, mergeExcludedEntryIds) {
        buildMergedLedgerDisplayItems(entries, mergeSimilarStatistics, mergeExcludedEntryIds)
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .elasticVerticalOverscroll(reboundDampingRatio = 1f),
        // This page already draws its own elastic edge displacement. Leaving
        // LazyColumn's platform overscroll enabled makes the two effects settle
        // at different times after release, which looks like a delayed second
        // scroll/jump at both the top and bottom edges.
        overscrollEffect = null,
        contentPadding = ledgerPagePadding(top = 4.dp, bottom = bottomClearance + 12.dp),
        verticalArrangement = if (entries.isEmpty()) EmptyDayLedgerArrangement else Arrangement.spacedBy(DayLedgerSpacing)
    ) {
        item {
            DayTotalsCard(day, expense, income, onChooseDate)
        }
        weeklySummary?.let { summary ->
            item {
                WeeklySummaryCard(summary)
            }
        }
        item {
            Text(
                "小账本 · ${entries.size} 笔",
                modifier = Modifier.padding(top = 8.dp, start = 3.dp),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        if (entries.isEmpty()) {
            item {
                Text(
                    "这一天没有记录喔(◦˙▽˙◦)",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(displayItems, key = { it.key }) { item ->
                when (item) {
                    is MergedLedgerDisplayItem.Entry -> {
                        val entry = item.value
                        LedgerEntryRow(
                            entry = entry,
                            modifier = Modifier.ledgerRowEntrance(newEntryId == entry.id),
                            selected = entry.id in selectedIds,
                            selectionMode = selectionMode,
                            showSpecificTime = showSpecificTime,
                            hideMarkers = hideMarkers,
                            onClick = { if (selectionMode) onToggle(listOf(entry)) else onEdit(entry) },
                            onMarkerClick = if (hideMarkers || entry.type == EntryType.NOTE) null else ({ onMark(entry) }),
                            onLongClick = { onLongClick(listOf(entry)) },
                            onSwipeDelete = if (selectionMode) null else ({ onSwipeDelete(listOf(entry)) }),
                        )
                    }

                    is MergedLedgerDisplayItem.Group -> {
                        val groupEntries = item.value.entries
                        LedgerEntryRow(
                            entry = item.value.summaryEntry,
                            modifier = Modifier.ledgerRowEntrance(groupEntries.any { it.id == newEntryId }),
                            selected = groupEntries.all { it.id in selectedIds },
                            selectionMode = selectionMode,
                            showSpecificTime = showSpecificTime,
                            hideMarkers = hideMarkers,
                            onClick = {
                                if (selectionMode) onToggle(groupEntries)
                                else onOpenMergedGroup(item.value)
                            },
                            onMarkerClick = null,
                            onLongClick = { onLongClick(groupEntries) },
                            onSwipeDelete = if (selectionMode) null else ({ onSwipeDelete(groupEntries) }),
                        )
                    }
                }
            }
        }
    }
}

private data class WeeklySummary(
    val expenseCents: Long,
    val incomeCents: Long
) {
    val balanceCents: Long get() = incomeCents - expenseCents
}

private fun weeklySummaryForSunday(entries: List<LedgerEntry>, timestamp: Long): WeeklySummary? {
    val sunday = Calendar.getInstance().apply {
        timeInMillis = timestamp
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    if (sunday.get(Calendar.DAY_OF_WEEK) != Calendar.SUNDAY) return null

    val mondayStart = (sunday.clone() as Calendar).apply {
        add(Calendar.DAY_OF_MONTH, -6)
    }.timeInMillis
    val nextMonday = (sunday.clone() as Calendar).apply {
        add(Calendar.DAY_OF_MONTH, 1)
    }.timeInMillis

    var expense = 0L
    var income = 0L
    entries.forEach { entry ->
        if (entry.timestamp in mondayStart until nextMonday) {
            when (entry.type) {
                EntryType.EXPENSE -> expense += entry.amountCents
                EntryType.INCOME -> income += entry.amountCents
                EntryType.NOTE -> Unit
            }
        }
    }
    return WeeklySummary(expense, income)
}

@Composable
private fun WeeklySummaryCard(summary: WeeklySummary) {
    Card(
        modifier = Modifier.fillMaxWidth().ledgerModuleShadow(MaterialTheme.shapes.large),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WeeklyTotal("本周支出", -summary.expenseCents, Modifier.weight(1f))
            WeeklyTotal("本周收入", summary.incomeCents, Modifier.weight(1f))
            WeeklyTotal("本周结余", summary.balanceCents, Modifier.weight(1f))
        }
    }
}

@Composable
private fun WeeklyTotal(label: String, cents: Long, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            signedWeeklyMoney(cents),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun signedWeeklyMoney(cents: Long): String = when {
    cents > 0 -> "￥+${formatMoney(cents)}"
    cents < 0 -> "￥-${formatMoney(-cents)}"
    else -> "￥0.00"
}

private fun startOfLocalDay(timestamp: Long): Long = Calendar.getInstance().run {
    timeInMillis = timestamp
    set(Calendar.HOUR_OF_DAY, 12)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
    timeInMillis
}

private fun endOfLocalDay(timestamp: Long): Long = Calendar.getInstance().run {
    timeInMillis = timestamp
    set(Calendar.HOUR_OF_DAY, 23)
    set(Calendar.MINUTE, 59)
    set(Calendar.SECOND, 59)
    set(Calendar.MILLISECOND, 999)
    timeInMillis
}

private fun dayDifference(from: Long, to: Long): Int {
    val zone = ZoneId.systemDefault()
    val first = Instant.ofEpochMilli(from).atZone(zone).toLocalDate()
    val second = Instant.ofEpochMilli(to).atZone(zone).toLocalDate()
    return ChronoUnit.DAYS.between(first, second).toInt()
}

private fun dailyDateLabel(timestamp: Long): String = Calendar.getInstance().run {
    timeInMillis = timestamp
    "${get(Calendar.MONTH) + 1}月${get(Calendar.DAY_OF_MONTH)}日"
}

private fun weekdayLabel(timestamp: Long): String = Calendar.getInstance().run {
    timeInMillis = timestamp
    listOf("星期日", "星期一", "星期二", "星期三", "星期四", "星期五", "星期六")[get(Calendar.DAY_OF_WEEK) - 1]
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MonthlyArchiveScreen(
    month: String,
    entries: List<LedgerEntry>,
    places: List<Place>,
    preferences: AppPreferences,
    onBack: () -> Unit,
    onSave: (LedgerEntry) -> Unit,
    onAddPlace: (Place) -> Place,
    onDeleteEntries: (Set<Long>) -> Unit,
    onRestoreEntries: (List<LedgerEntry>) -> Unit
) {
    var editing by remember { mutableStateOf<LedgerEntry?>(null) }
    var markingEntry by remember { mutableStateOf<LedgerEntry?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val expenseEntries = entries.filter { it.type == EntryType.EXPENSE }.map(LedgerEntry::withMultiExpenseTags)
    val expense = expenseEntries.sumOf { it.amountCents }
    val income = entries.filter { it.type == EntryType.INCOME }.sumOf { it.amountCents }
    val dining = expenseEntries.filter(LedgerEntry::isMultiLevelDiningExpense).sumOf { it.amountCents }
    val supermarketPlaceIds = remember(places) {
        places.filter { it.kind == PlaceKind.SUPERMARKET }.map { it.id }.toSet()
    }
    val supermarketNames = remember(places) {
        (places.filter { it.kind == PlaceKind.SUPERMARKET }.map { it.name } +
            PlaceCatalog.entries.filter { it.kind == PlaceKind.SUPERMARKET }.map { it.name })
            .map { it.trim().lowercase() }
            .toSet()
    }
    val supermarketShopping = expenseEntries.filter { entry ->
        entry.isMultiLevelShoppingExpense() ||
            entry.placeId?.let(supermarketPlaceIds::contains) == true ||
            entry.placeName?.trim()?.lowercase()?.let(supermarketNames::contains) == true
    }.sumOf { it.amountCents }
    val days = entries.groupBy { dayOfMonthLabel(it.timestamp) }
        .toList().sortedBy { (_, values) -> values.minOf { it.timestamp } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            LedgerSnackbarHost(
                snackbarHostState,
                Modifier.navigationBarsPadding().padding(bottom = 82.dp)
            )
        },
        topBar = {
            TopAppBar(
                title = { Text(monthTitle(month), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).elasticVerticalOverscroll(),
            contentPadding = ledgerPagePadding(top = 4.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    MonthlySummaryCard(
                        label = "结余",
                        value = formatSignedMoney(income - expense),
                        modifier = Modifier.fillMaxWidth(),
                        emphasized = true
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        MonthlySummaryCard("支出", "￥-${formatMoney(expense)}", Modifier.weight(1f))
                        MonthlySummaryCard("收入", "￥+${formatMoney(income)}", Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        MonthlySummaryCard("餐饮", "￥-${formatMoney(dining)}", Modifier.weight(1f))
                        MonthlySummaryCard("购物", "￥-${formatMoney(supermarketShopping)}", Modifier.weight(1f))
                    }
                }
            }
            if (days.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                        Text("这个月还没有记录", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                days.forEach { (day, dayEntries) ->
                    item(key = "header-$day") {
                        val out = dayEntries.filter { it.type == EntryType.EXPENSE }.sumOf { it.amountCents }
                        val incoming = dayEntries.filter { it.type == EntryType.INCOME }.sumOf { it.amountCents }
                        Row(
                            Modifier.fillMaxWidth().padding(top = 10.dp, start = 3.dp, end = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(day, fontWeight = FontWeight.Bold)
                            Text(
                                "支 ¥${formatMoney(out)}  ·  收 ¥${formatMoney(incoming)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    itemsIndexed(orderDailyLedgerEntries(dayEntries), key = { _, entry -> entry.id }) { _, entry ->
                        LedgerEntryRow(
                            entry = entry,
                            showSpecificTime = preferences.showSpecificTime,
                            hideMarkers = preferences.hideEntryMarkers,
                            onClick = { editing = entry },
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
                }
            }
        }
    }

    editing?.let { entry ->
        EntryEditorSheet(
            editing = entry,
            places = places,
            recentEntries = entries,
            initialTimestamp = entry.timestamp,
            customEntryTimeEnabled = preferences.showSpecificTime && preferences.customEntryTimeEnabled,
            showRecentFrequent = preferences.showRecentFrequent,
            onAddPlace = onAddPlace,
            onDismiss = { editing = null },
            onSave = { onSave(it); editing = null },
            onDelete = null
        )
    }
    markingEntry?.let { entry ->
        if (entry.type == EntryType.EXPENSE) {
            CategoryPickerDialog(entry, preferences, { markingEntry = null }) { category, categories ->
                onSave(entry.copy(
                    category = category,
                    multiLevelCategory = category,
                    multiLevelCategories = categories
                ))
                markingEntry = null
            }
        } else if (entry.type == EntryType.INCOME) {
            IncomeSourcePickerDialog(entry, { markingEntry = null }) { source ->
                onSave(entry.copy(incomeSource = source))
                markingEntry = null
            }
        }
    }
}

@Composable
private fun MonthlySummaryCard(
    label: String,
    value: String,
    modifier: Modifier,
    emphasized: Boolean = false
) {
    val shape = if (emphasized) MaterialTheme.shapes.large else MaterialTheme.shapes.medium
    Card(
        modifier = modifier.ledgerModuleShadow(shape),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = if (emphasized) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
            Text(value, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
internal fun MonthBooksDialog(
    months: List<String>,
    onDismiss: () -> Unit,
    onSelected: (String) -> Unit,
    onOtherSelected: (() -> Unit)? = null,
    entries: List<LedgerEntry> = emptyList(),
    onEntrySelected: ((LedgerEntry) -> Unit)? = null
) {
    val grouped = months.groupBy { it.substringBefore('-') }
    var searchMode by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val searchResults = remember(entries, searchQuery) {
        searchLedgerEntries(entries, searchQuery)
    }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "翻开哪一页？",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                if (onEntrySelected != null) {
                    IconButton(
                        onClick = {
                            searchMode = !searchMode
                            if (!searchMode) searchQuery = ""
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = if (searchMode) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = if (searchMode) "关闭搜索" else "搜索账单"
                        )
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (searchMode) {
                    OutlinedTextField(
                        colors = glassDialogFieldColors(),
                        value = searchQuery,
                        onValueChange = { searchQuery = it.take(50) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        placeholder = { Text("搜索账单关键词") },
                        shape = LedgerControlShape
                    )
                    when {
                        searchQuery.isBlank() -> {
                            Box(
                                Modifier.fillMaxWidth().height(128.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("输入关键词查找账单", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        searchResults.isEmpty() -> {
                            Box(
                                Modifier.fillMaxWidth().height(128.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("没有找到相关账单喔。", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        else -> {
                            Text(
                                "找到 ${searchResults.size} 笔",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 390.dp)
                                    .elasticVerticalOverscroll(maxTravel = 30.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(searchResults, key = { it.id }) { entry ->
                                    LedgerSearchResult(
                                        entry = entry,
                                        onClick = { onEntrySelected?.invoke(entry) }
                                    )
                                }
                            }
                        }
                    }
                } else if (months.isEmpty() && onOtherSelected == null) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                        Text("还没有可以翻阅的月份喔。")
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 390.dp).elasticVerticalOverscroll(maxTravel = 30.dp),
                        verticalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        if (months.isEmpty() && onOtherSelected != null) {
                            item(key = "other-only-row") {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    MonthBookChoiceCard(
                                        label = "O",
                                        accessibilityLabel = "其他账本",
                                        onClick = onOtherSelected,
                                        modifier = Modifier.weight(1f)
                                    )
                                    repeat(2) { Box(Modifier.weight(1f)) }
                                }
                            }
                        }
                        grouped.entries.forEachIndexed { groupIndex, (year, yearMonths) ->
                            if (grouped.size > 1) {
                                item(key = "year-$year") { YearDivider(year) }
                            }
                            val choices = buildList<String?> {
                                if (groupIndex == 0 && onOtherSelected != null) add(null)
                                addAll(yearMonths)
                            }
                            choices.chunked(3).forEachIndexed { rowIndex, rowChoices ->
                                item(key = "$year-row-$rowIndex") {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        rowChoices.forEach { key ->
                                            MonthBookChoiceCard(
                                                label = key?.let(::monthBookLabel) ?: "O",
                                                accessibilityLabel = "其他账本".takeIf { key == null },
                                                onClick = {
                                                    if (key == null) {
                                                        onOtherSelected?.invoke()
                                                    } else {
                                                        onSelected(key)
                                                    }
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        repeat(3 - rowChoices.size) { Box(Modifier.weight(1f)) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("合上") } }
    )
}

internal fun searchLedgerEntries(entries: List<LedgerEntry>, query: String): List<LedgerEntry> {
    val terms = query.trim().lowercase().split(Regex("\\s+")).filter(String::isNotBlank)
    if (terms.isEmpty()) return emptyList()
    return entries.asSequence()
        .filter { entry ->
            val searchable = buildString {
                append(entry.title)
                append(' ')
                append(entry.note)
                append(' ')
                append(entry.placeName.orEmpty())
                append(' ')
                append(markerLabelOf(entry).orEmpty())
                append(' ')
                append(entry.routeOrigin.orEmpty())
                append(' ')
                append(entry.routeDestination.orEmpty())
                append(' ')
                append(fullDayLabel(entry.timestamp))
            }.lowercase()
            terms.all(searchable::contains)
        }
        .sortedByDescending(LedgerEntry::timestamp)
        .toList()
}

@Composable
private fun LedgerSearchResult(entry: LedgerEntry, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(entry.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Text(
                    "${fullDayLabel(entry.timestamp)} · ${markerLabelOf(entry).orEmpty()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
            val signed = when (entry.type) {
                EntryType.INCOME -> entry.amountCents
                EntryType.EXPENSE -> -entry.amountCents
                EntryType.NOTE -> 0L
            }
            if (entry.type != EntryType.NOTE) {
                Text(formatSignedMoney(signed), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun MonthBookChoiceCard(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accessibilityLabel: String? = null
) {
    Surface(
        modifier = modifier.aspectRatio(0.86f).then(
            if (accessibilityLabel == null) Modifier else Modifier.semantics { contentDescription = accessibilityLabel }
        ),
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.surface,
            MaterialTheme.colorScheme.primaryContainer, 0.65f),
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
        ),
        shadowElevation = 1.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(6.dp)
                    .background(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.055f),
                        RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp)
                    )
            )
            Text(
                label,
                modifier = Modifier.padding(horizontal = 8.dp),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun YearDivider(year: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
        Text(
            "$year 年",
            modifier = Modifier.padding(horizontal = 10.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.72f)
        )
        HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
    }
}

private val LedgerTotalsEasing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

@Composable
private fun DayTotalsCard(day: Long, expense: Long, income: Long, onChooseDate: () -> Unit) {
    LedgerTotalsCard(day, expense, income, modifier = Modifier.ledgerModuleShadow(MaterialTheme.shapes.large)) {
        Box(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClickLabel = "选择账单日期", onClick = onChooseDate),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                dailyDateLabel(day),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
internal fun LedgerTotalsCard(
    stateKey: Long,
    expense: Long,
    income: Long,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    shape: Shape = MaterialTheme.shapes.large,
    heading: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val hasIncome = income != 0L
    var expanded by rememberSaveable(stateKey, hasIncome) { mutableStateOf(false) }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = containerColor, contentColor = colors.onSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 8.dp)
        ) {
            heading()
            val disclosure = if (hasIncome) {
                Modifier
                    .semantics { stateDescription = if (expanded) "已展开" else "已收起" }
                    .clickable(
                        role = Role.Button,
                        onClickLabel = if (expanded) "收起收入和结余" else "展开收入和结余"
                    ) { expanded = !expanded }
            } else Modifier
            Column(Modifier.fillMaxWidth().then(disclosure)) {
                LedgerTotalRow("支出", expense)
                if (hasIncome) {
                    AnimatedVisibility(
                        visible = expanded,
                        enter = expandVertically(tween(200, easing = LedgerTotalsEasing), expandFrom = Alignment.Top) +
                            fadeIn(tween(175, easing = LedgerTotalsEasing)),
                        exit = shrinkVertically(tween(200, easing = LedgerTotalsEasing), shrinkTowards = Alignment.Top) +
                            fadeOut(tween(150, easing = LedgerTotalsEasing))
                    ) {
                        Column {
                            LedgerTotalRow("收入", income)
                            LedgerTotalRow("结余", income - expense)
                        }
                    }
                }
                // The amounts are the touch target, so the indicator can use a short footer.
                Box(Modifier.fillMaxWidth().height(8.dp), contentAlignment = Alignment.CenterEnd) {
                    if (hasIncome) LedgerTotalsArrow(expanded, lerp(colors.primary, colors.surface, 0.46f))
                }
            }
        }
    }
}

@Composable
private fun LedgerTotalsArrow(expanded: Boolean, tint: Color) {
    val rotation = animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(200, easing = LedgerTotalsEasing),
        label = "ledger_amounts_disclosure"
    )
    Canvas(Modifier.size(width = 10.dp, height = 7.dp).graphicsLayer {
        rotationZ = rotation.value
    }) {
        val radius = 1.35.dp.toPx()
        val triangle = Path().apply {
            moveTo(radius, radius)
            lineTo(size.width - radius, radius)
            lineTo(size.width / 2f, size.height - radius)
            close()
        }
        drawPath(triangle, tint)
        drawPath(triangle, tint, style = Stroke(width = radius * 2f, join = StrokeJoin.Round))
    }
}

@Composable
private fun LedgerTotalRow(label: String, cents: Long) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 32.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(
            "${formatMoney(cents)} 元",
            Modifier.weight(2f),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.End
        )
    }
}

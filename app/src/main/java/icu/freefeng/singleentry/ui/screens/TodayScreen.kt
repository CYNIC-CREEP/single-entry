package icu.freefeng.singleentry.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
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
import icu.freefeng.singleentry.ui.LocalLayoutScale
import icu.freefeng.singleentry.ui.elasticVerticalOverscroll
import icu.freefeng.singleentry.ui.dateTitle
import icu.freefeng.singleentry.ui.formatMoney
import icu.freefeng.singleentry.ui.formatSignedMoney
import icu.freefeng.singleentry.ui.isCurrentMonth
import icu.freefeng.singleentry.ui.isCurrentWeek
import icu.freefeng.singleentry.ui.isToday
import icu.freefeng.singleentry.ui.monthKey
import icu.freefeng.singleentry.ui.orderDailyLedgerEntries
import kotlinx.coroutines.launch

@Composable
fun TodayScreen(
    entries: List<LedgerEntry>,
    places: List<Place>,
    preferences: AppPreferences,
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
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val todayEntries = remember(entries) {
        orderDailyLedgerEntries(entries.filter { isToday(it.timestamp) })
    }
    val todayLabelParts = dateTitle().split(" ", limit = 2)
    val todayDate = todayLabelParts.firstOrNull().orEmpty()
    val todayWeekday = todayLabelParts.getOrNull(1).orEmpty()
    val haptics = LocalHapticFeedback.current
    val layoutScale = LocalLayoutScale.current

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
                        entries = entries,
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
                items(todayEntries, key = { it.id }) { entry ->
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

@Composable
private fun SummaryPager(entries: List<LedgerEntry>, preferences: AppPreferences, onClick: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val pageEntries = listOf(
        entries.filter { isToday(it.timestamp) },
        entries.filter { isCurrentWeek(it.timestamp) },
        entries.filter { isCurrentMonth(it.timestamp) }
    )
    val titles = listOf("今日支出", "本周支出", "本月支出")
    Column {
        HorizontalPager(state = pagerState, pageSpacing = 10.dp) { page ->
            val scope = pageEntries[page]
            val expense = scope.filter { it.type == EntryType.EXPENSE }.sumOf { it.amountCents }
            val income = scope.filter { it.type == EntryType.INCOME }.sumOf { it.amountCents }
            val balance = income - expense
            Card(
                modifier = Modifier.fillMaxWidth().height(126.dp).clickable(onClick = onClick),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp)) {
                    Text(titles[page], color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.SemiBold)
                    Text(
                        "¥ ${formatMoney(expense)}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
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
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.Center) {
            repeat(3) { index ->
                val indicatorWidth by animateDpAsState(
                    if (pagerState.currentPage == index) 16.dp else 6.dp,
                    tween(220),
                    label = "summary_indicator"
                )
                Box(
                    Modifier.padding(horizontal = 3.dp).size(indicatorWidth, 6.dp)
                        .clip(CircleShape)
                        .background(if (pagerState.currentPage == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                )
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

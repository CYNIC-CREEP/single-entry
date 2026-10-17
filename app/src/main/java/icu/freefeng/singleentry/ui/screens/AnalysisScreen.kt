package icu.freefeng.singleentry.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card as MaterialCard
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import icu.freefeng.singleentry.ui.SettingsScaffold as Scaffold
import icu.freefeng.singleentry.ui.plus
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import icu.freefeng.singleentry.data.AppPreferences
import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.LedgerEntry
import icu.freefeng.singleentry.data.budgetForMonth
import icu.freefeng.singleentry.data.categoryOf
import icu.freefeng.singleentry.data.expenseBudgetForYear
import icu.freefeng.singleentry.ui.LocalLayoutScale
import icu.freefeng.singleentry.ui.analysisBalanceContainer
import icu.freefeng.singleentry.ui.softCardShadow
import icu.freefeng.singleentry.ui.elasticVerticalOverscroll
import icu.freefeng.singleentry.ui.formatMoney
import icu.freefeng.singleentry.ui.formatSignedMoney
import icu.freefeng.singleentry.ui.monthBookLabel
import icu.freefeng.singleentry.ui.monthKey
import icu.freefeng.singleentry.ui.monthTitle
import java.util.Calendar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sqrt

@Composable
private fun analysisPageBackgroundColor(): Color = MaterialTheme.colorScheme.background

@Composable
private fun analysisMainCardColor(): Color {
    val colors = MaterialTheme.colorScheme
    // Keep analysis cards one visible step above the page while inheriting the
    // active palette. The previous fixed warm beige stayed behind after a theme
    // switch and made mint/purple palettes look mixed together.
    return lerp(colors.surface, colors.surfaceVariant, 0.68f)
}

@Composable
private fun analysisInnerItemColor(): Color {
    val colors = MaterialTheme.colorScheme
    // Inner ranking rows are lighter than their parent card, with a restrained
    // primary tint so their hierarchy remains clear in every palette.
    return lerp(colors.surface, colors.primaryContainer, 0.10f)
}

/** A paging/animation host owns the shadow when its child must be clipped. */
@Composable
private fun Card(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    colors: CardColors = CardDefaults.cardColors(),
    drawShadow: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    MaterialCard(modifier = if (drawShadow) modifier.softCardShadow(shape) else modifier,
        shape = shape, colors = colors,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp), content = content)
}

@Composable
fun AnalysisScreen(
    entries: List<LedgerEntry>,
    preferences: AppPreferences,
    onNavigateLedgerDay: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentMonthStart = remember { startOfMonth(System.currentTimeMillis()) }
    var monthOffset by remember(preferences.recent30DaysAnalysisEnabled) {
        mutableIntStateOf(if (preferences.recent30DaysAnalysisEnabled) RECENT_30_DAYS_OFFSET else 0)
    }
    val isAnnual = monthOffset == ANNUAL_SUMMARY_OFFSET
    val isRecent30Days = monthOffset == RECENT_30_DAYS_OFFSET
    val selectedMonth = remember(monthOffset, currentMonthStart) {
        if (monthOffset >= 0) moveMonth(currentMonthStart, -monthOffset) else currentMonthStart
    }
    val key = monthKey(selectedMonth)
    val now = Calendar.getInstance()
    val selectedYear = if (isAnnual) now.get(Calendar.YEAR) else Calendar.getInstance().run {
        timeInMillis = selectedMonth
        get(Calendar.YEAR)
    }
    val referenceTime = remember { System.currentTimeMillis() }
    val recent30Start = remember(referenceTime) { startOfLocalDay(referenceTime) - 29L * DAY_MILLIS }
    val periodLabel = when {
        isAnnual -> "本年度"
        isRecent30Days -> "最近30天"
        else -> "本月"
    }
    val periodEntries = remember(entries, key, isAnnual, isRecent30Days, selectedYear, recent30Start, referenceTime) {
        if (isAnnual) {
            entries.filter { calendarYear(it.timestamp) == selectedYear }
        } else if (isRecent30Days) {
            entries.filter { it.timestamp in recent30Start..referenceTime }
        } else {
            entries.filter { monthKey(it.timestamp) == key }
        }
    }
    val expenses = periodEntries.filter { it.type == EntryType.EXPENSE }
    val incomes = periodEntries.filter { it.type == EntryType.INCOME }
    val expense = expenses.sumOf { it.amountCents }
    val income = incomes.sumOf { it.amountCents }
    val balance = income - expense
    val calendar = Calendar.getInstance().apply { timeInMillis = selectedMonth }
    val currentMonth = calendar.get(Calendar.YEAR) == now.get(Calendar.YEAR) && calendar.get(Calendar.MONTH) == now.get(Calendar.MONTH)
    val observedUnits = when {
        isAnnual -> now.get(Calendar.MONTH) + 1
        isRecent30Days -> 30
        currentMonth -> now.get(Calendar.DAY_OF_MONTH)
        else -> calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    }
    val rhythmExpenses = remember(expenses, observedUnits, isAnnual, isRecent30Days, recent30Start) {
        val totals = expenses.groupBy {
            Calendar.getInstance().apply { timeInMillis = it.timestamp }.let { entryCalendar ->
                when {
                    isAnnual -> entryCalendar.get(Calendar.MONTH) + 1
                    isRecent30Days -> ((startOfLocalDay(it.timestamp) - recent30Start) / DAY_MILLIS).toInt() + 1
                    else -> entryCalendar.get(Calendar.DAY_OF_MONTH)
                }
            }
        }
            .mapValues { (_, list) -> list.sumOf { it.amountCents } }
        (1..observedUnits).map { totals[it] ?: 0L }
    }
    val rhythmCategories = remember(expenses, observedUnits, isAnnual, isRecent30Days, recent30Start) {
        expenses
            .groupBy { it.category }
            .entries
            .sortedByDescending { (_, categoryEntries) -> categoryEntries.sumOf { it.amountCents } }
            .take(5)
            .map { (category, categoryEntries) ->
                val totals = categoryEntries.groupBy {
                    Calendar.getInstance().apply { timeInMillis = it.timestamp }.let { entryCalendar ->
                        when {
                            isAnnual -> entryCalendar.get(Calendar.MONTH) + 1
                            isRecent30Days -> ((startOfLocalDay(it.timestamp) - recent30Start) / DAY_MILLIS).toInt() + 1
                            else -> entryCalendar.get(Calendar.DAY_OF_MONTH)
                        }
                    }
                }.mapValues { (_, list) -> list.sumOf { it.amountCents } }
                CategoryRhythmSeries(category, (1..observedUnits).map { totals[it] ?: 0L })
            }
    }
    val categoryTotals = expenses.groupBy { it.category }.mapValues { (_, list) -> list.sumOf { it.amountCents } }
        .toList().sortedByDescending { it.second }.take(5)
    val placeTotals = expenses
        .mapNotNull { entry -> entry.placeName?.trim()?.takeIf(String::isNotEmpty)?.let { it to entry.amountCents } }
        .groupBy({ it.first }, { it.second })
        .mapValues { (_, amounts) -> amounts.sum() }
        .toList()
        .sortedWith(compareByDescending<Pair<String, Long>> { it.second }.thenBy { it.first })
        .take(5)
    val expenseFrequent = remember(expenses, preferences.mergeSimilarExpenseKeywords) {
        keywordFrequency(expenses, mergeSimilarExpenses = preferences.mergeSimilarExpenseKeywords)
    }
    val incomeFrequent = remember(incomes) { keywordFrequency(incomes, mergeSimilarExpenses = false) }
    val previousKey = monthKey(moveMonth(selectedMonth, -1))
    val previousExpense = if (isAnnual) {
        entries.filter {
            it.type == EntryType.EXPENSE &&
                isInYearThroughMonthDay(it.timestamp, selectedYear - 1, now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH))
        }.sumOf { it.amountCents }
    } else if (isRecent30Days) {
        val previousStart = recent30Start - 30L * DAY_MILLIS
        entries.filter {
            it.type == EntryType.EXPENSE && it.timestamp >= previousStart && it.timestamp < recent30Start
        }.sumOf { it.amountCents }
    } else {
        entries.filter { it.type == EntryType.EXPENSE && monthKey(it.timestamp) == previousKey }.sumOf { it.amountCents }
    }
    val changePercent = if (previousExpense > 0) ((expense - previousExpense) * 100.0 / previousExpense) else null
    val budgetCents = (
        if (isAnnual) {
            preferences.expenseBudgetForYear(selectedYear)
        } else {
            preferences.budgetForMonth(key).expenseBudget
        } * 100
    ).toLong()
    val budgetProgress = if (budgetCents > 0) expense.toFloat() / budgetCents else 0f
    val scale = LocalLayoutScale.current
    var selectedKeyword by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedKeywordIncome by rememberSaveable { mutableStateOf(false) }
    var selectedDestinationPage by rememberSaveable { mutableIntStateOf(-1) }
    var selectedDestinationValue by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler(enabled = selectedKeyword != null || selectedDestinationValue != null) {
        selectedKeyword = null
        selectedDestinationPage = -1
        selectedDestinationValue = null
    }

    selectedDestinationValue?.let { value ->
        val detailLabel = if (selectedDestinationPage == 0) categoryOf(value).label else value
        val matchingEntries = periodEntries.filter { entry ->
            entry.type == EntryType.EXPENSE && when (selectedDestinationPage) {
                0 -> entry.category == value
                2 -> entry.placeName?.trim() == value
                else -> false
            }
        }
        KeywordStatisticsScreen(
            keyword = detailLabel,
            entries = matchingEntries,
            onBack = {
                selectedDestinationPage = -1
                selectedDestinationValue = null
            },
            onEntryClick = if (preferences.jumpToDailyLedger) {
                { entry: LedgerEntry ->
                    selectedDestinationPage = -1
                    selectedDestinationValue = null
                    onNavigateLedgerDay(entry.timestamp)
                }
            } else null
        )
        return
    }

    selectedKeyword?.let { keyword ->
        val matchingEntries = periodEntries.filter { entry ->
            val expectedType = if (selectedKeywordIncome) EntryType.INCOME else EntryType.EXPENSE
            entry.type == expectedType && keyword in keywordCandidates(
                entry = entry,
                mergeSimilarExpenses = !selectedKeywordIncome && preferences.mergeSimilarExpenseKeywords
            )
        }
        KeywordStatisticsScreen(
            keyword = keyword,
            entries = matchingEntries,
            onBack = {
                selectedKeyword = null
            },
            onEntryClick = if (preferences.jumpToDailyLedger) {
                { entry: LedgerEntry ->
                    selectedKeyword = null
                    onNavigateLedgerDay(entry.timestamp)
                }
            } else null
        )
        return
    }

    icu.freefeng.singleentry.ui.ScrollEdgeLayout(
        modifier = modifier
            .fillMaxSize()
            .background(analysisPageBackgroundColor())
            .statusBarsPadding(),
        topBar = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 18.dp * scale,
                    top = 16.dp * scale,
                    end = 18.dp * scale,
                    bottom = 10.dp * scale
                )
        ) {
            Text("账本分析", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
            Text(
                text = when {
                    isAnnual -> "从记录里看见 ${selectedYear}年 的生活节奏"
                    isRecent30Days -> "从最近30天里看见生活节奏"
                    else -> "从记录里看见 ${monthTitle(key)} 的生活节奏"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }) { topInset ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().elasticVerticalOverscroll(),
            contentPadding = PaddingValues(18.dp * scale, topInset + 2.dp * scale, 18.dp * scale, 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp * scale)
        ) {
        item {
            MonthSummaryCards(
                entries = entries,
                currentMonthStart = currentMonthStart,
                monthOffset = monthOffset,
                recent30DaysEnabled = preferences.recent30DaysAnalysisEnabled,
                referenceTime = referenceTime,
                onMonthOffsetChanged = { monthOffset = it }
            )
        }
        if (expenseFrequent.isNotEmpty() || incomeFrequent.isNotEmpty()) {
            item(key = "keyword_frequency") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle("关键词与频率")
                    KeywordFrequencyPager(
                        expenseItems = expenseFrequent,
                        incomeItems = incomeFrequent,
                        periodLabel = periodLabel,
                        periodOffset = monthOffset,
                        transitionStyle = preferences.analysisTransitionStyle,
                        onKeywordClick = { keyword, isIncomeKeyword ->
                            selectedKeywordIncome = isIncomeKeyword
                            selectedKeyword = keyword
                        }
                    )
                }
            }
        }
        item(key = "budget_trend") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionTitle("预算与趋势")
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = analysisMainCardColor()
                    ),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    if (budgetCents > 0) {
                                        "${if (isAnnual) "年度" else "月度"}预算已使用 ${(budgetProgress * 100).toInt()}%"
                                    } else {
                                        "尚未设置每月预算"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                                if (budgetCents > 0) Text("¥${formatMoney(budgetCents)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            LinearProgressIndicator(
                                progress = { budgetProgress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(8.dp),
                                color = if (budgetProgress > 1f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            )
                            Text(
                                when {
                                    budgetCents <= 0 -> "可以在“我 → 每月预算”中设置消费目标。"
                                    expense > budgetCents -> "已超出${if (isAnnual) "年度" else "月度"}预算 ¥${formatMoney(expense - budgetCents)}，接下来优先照顾必要支出。"
                                    changePercent == null -> if (isAnnual) {
                                        "去年同期暂无可比记录，继续记下去就能看到年度趋势。"
                                    } else {
                                        "这是第一个有可比记录的月份，继续记下去就能看到趋势。"
                                    }
                                    changePercent > 0 -> "比${if (isAnnual) "去年同期" else "上月"}多支出 ${"%.0f".format(changePercent)}%。"
                                    else -> "比${if (isAnnual) "去年同期" else "上月"}少支出 ${"%.0f".format(-changePercent)}%，节奏更轻盈。"
                                },
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                    }
                }
            }
        }
        if (categoryTotals.isNotEmpty() || placeTotals.isNotEmpty()) {
            item(key = "spending_destination") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle("消费去向")
                    SpendingDestinationPager(
                        categoryTotals = categoryTotals,
                        singleExpenses = expenses.sortedByDescending { it.amountCents }.take(5),
                        placeTotals = placeTotals,
                        periodLabel = periodLabel,
                        periodOffset = monthOffset,
                        transitionStyle = preferences.analysisTransitionStyle,
                        onRankClick = { page, value ->
                            selectedDestinationPage = page
                            selectedDestinationValue = value
                        }
                    )
                }
            }
        }
        if (rhythmExpenses.any { it > 0 }) {
            item(key = "rhythm_title") { SectionTitle(if (isAnnual) "每月消费节奏" else "每日消费节奏") }
            item(key = "rhythm_chart") {
                ExpenseRhythmPager(
                    values = rhythmExpenses,
                    categorySeries = rhythmCategories,
                    observedUnits = observedUnits,
                    expense = expense,
                    annual = isAnnual
                )
            }
        }
        }
    }
}

@Composable
private fun AnimatedPeriodBlock(
    monthOffset: Int,
    delayMillis: Int,
    content: @Composable () -> Unit
) {
    AnimatedContent(
        targetState = monthOffset,
        transitionSpec = {
            val movingToPast = targetState > initialState
            (slideInHorizontally(tween(300, delayMillis = delayMillis)) { width ->
                if (movingToPast) -width / 3 else width / 3
            } + fadeIn(tween(220, delayMillis = delayMillis))) togetherWith
                (slideOutHorizontally(tween(220)) { width ->
                    if (movingToPast) width / 4 else -width / 4
                } + fadeOut(tween(150)))
        },
        label = "analysis_period_block"
    ) {
        content()
    }
}

@Composable
private fun ScrollReveal(
    delayMillis: Int = 0,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (delayMillis > 0) delay(delayMillis.toLong())
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(320)) + slideInVertically(tween(380)) { it / 7 }
    ) {
        content()
    }
}

@Composable
private fun CascadeReveal(
    animationKey: Any?,
    order: Int,
    delayMillis: Long = (order * 58L).coerceAtMost(360L),
    fromLeft: Boolean = false,
    content: @Composable () -> Unit
) {
    var visible by remember(animationKey, order, delayMillis) { mutableStateOf(false) }
    LaunchedEffect(animationKey, order, delayMillis) {
        delay(delayMillis)
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        enter = if (fromLeft) {
            fadeIn(tween(180)) + slideInHorizontally(tween(225)) { -it / 4 }
        } else {
            fadeIn(tween(170)) +
                expandVertically(tween(205), expandFrom = Alignment.Top) +
                slideInVertically(tween(205)) { it / 8 }
        }
    ) {
        content()
    }
}

internal data class PeriodSummary(
    val label: String,
    val balance: Long,
    val expense: Long,
    val income: Long
)

private data class CategoryRhythmSeries(
    val category: String,
    val values: List<Long>
)

private fun Modifier.localPagerSwipe(
    currentPage: Int,
    pageCount: Int,
    onPageChanged: (Int) -> Unit
): Modifier = pointerInput(currentPage, pageCount, onPageChanged) {
    awaitEachGesture {
        // Main pass reaches this child before the surrounding app pager.  We
        // consume only gestures that switch the card's own pages; edge
        // gestures remain untouched and naturally continue to 今日 / 我.
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
        var horizontalDistance = 0f
        var verticalDistance = 0f
        var takesGesture: Boolean? = null
        var stillPressed = true
        do {
            val event = awaitPointerEvent(PointerEventPass.Main)
            val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
            change?.let {
                val delta = it.positionChange()
                horizontalDistance += delta.x
                verticalDistance += delta.y
                if (takesGesture == null &&
                    (abs(horizontalDistance) > viewConfiguration.touchSlop || abs(verticalDistance) > viewConfiguration.touchSlop)
                ) {
                    takesGesture = abs(horizontalDistance) > abs(verticalDistance) &&
                        ((horizontalDistance < 0f && currentPage < pageCount - 1) ||
                            (horizontalDistance > 0f && currentPage > 0))
                }
                if (takesGesture == true) it.consume()
                stillPressed = it.pressed
            } ?: run { stillPressed = false }
        } while (stillPressed)
        if (takesGesture == true && abs(horizontalDistance) > 42.dp.toPx()) {
            val target = if (horizontalDistance < 0f) currentPage + 1 else currentPage - 1
            onPageChanged(target.coerceIn(0, pageCount - 1))
        }
    }
}

private data class LocalPagerGestureResult(
    val ownsGesture: Boolean,
    val startPage: Int,
    val horizontalDistance: Float
)

/**
 * A small pager whose content follows the finger. Only directions with a
 * neighbouring local page are consumed; edge swipes remain available to the
 * app's 今日 / 分析 / 我 pager.
 */
@Composable
private fun InteractiveCardPager(
    currentPage: Int,
    pageCount: Int,
    onPageChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (page: Int, incomingAnimationKey: Int?) -> Unit
) {
    val safePageCount = pageCount.coerceAtLeast(1)
    var visualPage by remember { mutableIntStateOf(currentPage.coerceIn(0, safePageCount - 1)) }
    var dragOffsetPx by remember { mutableStateOf(0f) }
    var viewportWidthPx by remember { mutableIntStateOf(0) }
    var localGestureInProgress by remember { mutableStateOf(false) }
    var incomingPage by remember { mutableStateOf<Int?>(null) }
    var transitionSerial by remember { mutableIntStateOf(0) }
    val latestCurrentPage by rememberUpdatedState(currentPage)
    val latestOnPageChanged by rememberUpdatedState(onPageChanged)

    // A local page may also be changed by restored state. Do not snap while a
    // finger is driving the card, otherwise the page can jump under the drag.
    LaunchedEffect(currentPage, safePageCount, localGestureInProgress) {
        if (!localGestureInProgress) {
            visualPage = currentPage.coerceIn(0, safePageCount - 1)
            dragOffsetPx = 0f
        }
    }

    Box(
        modifier
            .softCardShadow(RoundedCornerShape(22.dp))
            .clipToBounds()
            .onSizeChanged { viewportWidthPx = it.width }
            .pointerInput(safePageCount, viewportWidthPx) {
                if (viewportWidthPx <= 0 || safePageCount <= 1) return@pointerInput
                while (true) {
                    val gesture = awaitPointerEventScope {
                        // Main pass visits the child before the surrounding app
                        // pager. We consume only after direction lock *and* only
                        // when that direction has a neighbouring local page.
                        // At either edge nothing is consumed, so the exact same
                        // gesture continues into Today / Analysis / Profile.
                        val down = awaitFirstDown(
                            requireUnconsumed = false,
                            pass = PointerEventPass.Main
                        )
                        val startPage = visualPage.coerceIn(0, safePageCount - 1)
                        var horizontalDistance = 0f
                        var verticalDistance = 0f
                        var ownsGesture: Boolean? = null
                        var stillPressed = true

                        do {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                            if (change == null) {
                                stillPressed = false
                            } else {
                                val delta = change.positionChange()
                                horizontalDistance += delta.x
                                verticalDistance += delta.y

                                if (ownsGesture == null &&
                                    (abs(horizontalDistance) > viewConfiguration.touchSlop ||
                                        abs(verticalDistance) > viewConfiguration.touchSlop)
                                ) {
                                    val horizontal = abs(horizontalDistance) > abs(verticalDistance)
                                    val hasLocalPage =
                                        (horizontalDistance < 0f && startPage < safePageCount - 1) ||
                                            (horizontalDistance > 0f && startPage > 0)
                                    ownsGesture = horizontal && hasLocalPage
                                    localGestureInProgress = ownsGesture == true
                                    if (ownsGesture == true) {
                                        incomingPage = if (horizontalDistance < 0f) {
                                            startPage + 1
                                        } else {
                                            startPage - 1
                                        }
                                        transitionSerial += 1
                                    }
                                }

                                if (ownsGesture == true) {
                                    change.consume()
                                    dragOffsetPx = horizontalDistance.coerceIn(
                                        -viewportWidthPx.toFloat(),
                                        viewportWidthPx.toFloat()
                                    )
                                }
                                stillPressed = change.pressed
                            }
                        } while (stillPressed)
                        LocalPagerGestureResult(
                            ownsGesture = ownsGesture == true,
                            startPage = startPage,
                            horizontalDistance = horizontalDistance
                        )
                    }

                    if (gesture.ownsGesture) {
                        val width = viewportWidthPx.toFloat()
                        val commitDistance = (width * 0.18f).coerceAtLeast(42.dp.toPx())
                        val targetPage = when {
                            gesture.horizontalDistance <= -commitDistance -> gesture.startPage + 1
                            gesture.horizontalDistance >= commitDistance -> gesture.startPage - 1
                            else -> gesture.startPage
                        }.coerceIn(0, safePageCount - 1)
                        val targetOffset = when {
                            targetPage > gesture.startPage -> -width
                            targetPage < gesture.startPage -> width
                            else -> 0f
                        }
                        val animation = Animatable(dragOffsetPx)
                        animation.animateTo(targetOffset, tween(240)) {
                            dragOffsetPx = value
                        }

                        // Update the page and offset together before the next
                        // frame. This avoids a one-frame flash of the old card.
                        visualPage = targetPage
                        dragOffsetPx = 0f
                        localGestureInProgress = false
                        if (targetPage != latestCurrentPage) latestOnPageChanged(targetPage)
                    } else {
                        localGestureInProgress = false
                        incomingPage = null
                        dragOffsetPx = 0f
                    }
                }
            }
    ) {
        val width = viewportWidthPx.toFloat()
        repeat(safePageCount) { page ->
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = (page - visualPage) * width + dragOffsetPx
                    }
            ) {
                content(page, transitionSerial.takeIf { page == incomingPage })
            }
        }
    }
}

private fun synchronizedRankDelay(index: Int): Long = (index * 65L).coerceAtMost(300L)

private data class KeywordRankAnimationState(
    val periodOffset: Int,
    val page: Int,
    val keyword: String,
    val count: Int
)

private data class SpendingRankAnimationState(
    val periodOffset: Int,
    val page: Int,
    val label: String,
    val cents: Long
)

private data class SpendingDestinationRow(
    val label: String,
    val cents: Long,
    val value: String?
)

@Composable
private fun KeywordFrequencyPager(
    expenseItems: List<Pair<String, Int>>,
    incomeItems: List<Pair<String, Int>>,
    periodLabel: String,
    periodOffset: Int,
    transitionStyle: Int,
    onKeywordClick: (String, Boolean) -> Unit
) {
    var currentPage by rememberSaveable { mutableIntStateOf(0) }
    var fadeTransitionSerial by rememberSaveable { mutableIntStateOf(0) }
    val visibleRows = maxOf(expenseItems.size, incomeItems.size).coerceAtLeast(1)
    val pagerHeight = (70 + visibleRows * 47).dp
    if (transitionStyle == 0) {
        InteractiveCardPager(
            currentPage = currentPage,
            pageCount = 2,
            onPageChanged = { currentPage = it },
            modifier = Modifier.fillMaxWidth().height(pagerHeight)
        ) { page, incomingAnimationKey ->
            KeywordFrequencyCard(
                page = page,
                expenseItems = expenseItems,
                incomeItems = incomeItems,
                periodLabel = periodLabel,
                periodOffset = periodOffset,
                animateIncomingRows = incomingAnimationKey != null,
                incomingAnimationKey = incomingAnimationKey,
                onKeywordClick = onKeywordClick
            )
        }
    } else {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(pagerHeight)
                .localPagerSwipe(currentPage, 2) {
                    currentPage = it
                    fadeTransitionSerial += 1
                },
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = analysisMainCardColor()
            ),
        ) {
            AnimatedContent(
                targetState = currentPage,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    val movingForward = targetState > initialState
                    (slideInVertically(tween(250)) { height -> if (movingForward) height / 7 else -height / 7 } +
                        fadeIn(tween(190))) togetherWith
                        (slideOutVertically(tween(180)) { height -> if (movingForward) -height / 9 else height / 9 } +
                            fadeOut(tween(135)))
                },
                label = "keyword_local_page"
            ) { page ->
                KeywordFrequencyPageContent(
                    page = page,
                    expenseItems = expenseItems,
                    incomeItems = incomeItems,
                    periodLabel = periodLabel,
                    periodOffset = periodOffset,
                    animateIncomingRows = true,
                    incomingAnimationKey = "fade:$fadeTransitionSerial:$page",
                    onKeywordClick = onKeywordClick
                )
            }
        }
    }
}

@Composable
private fun KeywordFrequencyCard(
    page: Int,
    expenseItems: List<Pair<String, Int>>,
    incomeItems: List<Pair<String, Int>>,
    periodLabel: String,
    periodOffset: Int,
    animateIncomingRows: Boolean,
    incomingAnimationKey: Any?,
    onKeywordClick: (String, Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(22.dp),
        drawShadow = false,
        colors = CardDefaults.cardColors(
            containerColor = analysisMainCardColor()
        ),
    ) {
        KeywordFrequencyPageContent(
            page = page,
            expenseItems = expenseItems,
            incomeItems = incomeItems,
            periodLabel = periodLabel,
            periodOffset = periodOffset,
            animateIncomingRows = animateIncomingRows,
            incomingAnimationKey = incomingAnimationKey,
            onKeywordClick = onKeywordClick
        )
    }
}

@Composable
private fun KeywordFrequencyPageContent(
    page: Int,
    expenseItems: List<Pair<String, Int>>,
    incomeItems: List<Pair<String, Int>>,
    periodLabel: String,
    periodOffset: Int,
    animateIncomingRows: Boolean,
    incomingAnimationKey: Any?,
    onKeywordClick: (String, Boolean) -> Unit
) {
    val income = page == 1
    val items = if (income) incomeItems else expenseItems
    val accent = if (income) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
    val highlighted = if (income) {
        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.52f)
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f)
    }
    Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(
            text = if (income) "收入关键词" else "支出关键词",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = accent
        )
        if (items.isEmpty()) {
            Text(
                text = if (income) "${periodLabel}暂无收入关键词" else "${periodLabel}暂无支出关键词",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 5.dp)
            )
        } else {
            items.forEachIndexed { index, (keyword, count) ->
                val row: @Composable () -> Unit = {
                    KeywordRankRow(
                        index = index,
                        state = KeywordRankAnimationState(periodOffset, page, keyword, count),
                        accent = accent,
                        highlighted = highlighted,
                        onKeywordClick = onKeywordClick
                    )
                }
                if (animateIncomingRows) {
                    CascadeReveal(
                        animationKey = "keyword:$periodOffset:$page:$incomingAnimationKey",
                        order = index,
                        delayMillis = synchronizedRankDelay(index),
                        fromLeft = true,
                        content = row
                    )
                } else {
                    row()
                }
            }
        }
    }
}

@Composable
private fun KeywordRankRow(
    index: Int,
    state: KeywordRankAnimationState,
    accent: androidx.compose.ui.graphics.Color,
    highlighted: androidx.compose.ui.graphics.Color,
    onKeywordClick: (String, Boolean) -> Unit
) {
    val itemColor = analysisInnerItemColor()
    val firstItemColor = lerp(itemColor, highlighted.copy(alpha = 1f), 0.22f)
    AnimatedContent(
        targetState = state,
        modifier = Modifier.fillMaxWidth().softCardShadow(RoundedCornerShape(15.dp), strength = 0.6f),
        contentAlignment = Alignment.Center,
        transitionSpec = {
            val delayMillis = synchronizedRankDelay(index).toInt()
            if (targetState.periodOffset == initialState.periodOffset) {
                // A late database refresh must not look like a user-initiated page swipe.
                fadeIn(tween(180, delayMillis = delayMillis)) togetherWith
                    fadeOut(tween(120, delayMillis = delayMillis))
            } else {
                val movingToPast = summaryAnimationPosition(targetState.periodOffset) >
                    summaryAnimationPosition(initialState.periodOffset)
                (slideInHorizontally(tween(240, delayMillis = delayMillis)) { width ->
                    if (movingToPast) -width / 4 else width / 4
                } +
                    fadeIn(tween(190, delayMillis = delayMillis))) togetherWith
                    (slideOutHorizontally(tween(170, delayMillis = delayMillis)) { width ->
                        if (movingToPast) width / 10 else -width / 10
                    } +
                        fadeOut(tween(120, delayMillis = delayMillis)))
            }
        },
        label = "keyword_rank_${index + 1}"
    ) { animatedState ->
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onKeywordClick(animatedState.keyword, animatedState.page == 1) },
            shape = RoundedCornerShape(15.dp),
            color = if (index == 0) firstItemColor else itemColor,
            shadowElevation = 0.dp
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("${index + 1}. ${animatedState.keyword}", fontWeight = FontWeight.SemiBold)
                Text("${animatedState.count}次", color = accent, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SpendingDestinationPager(
    categoryTotals: List<Pair<String, Long>>,
    singleExpenses: List<LedgerEntry>,
    placeTotals: List<Pair<String, Long>>,
    periodLabel: String,
    periodOffset: Int,
    transitionStyle: Int,
    onRankClick: (page: Int, value: String) -> Unit
) {
    var currentPage by rememberSaveable { mutableIntStateOf(0) }
    var fadeTransitionSerial by rememberSaveable { mutableIntStateOf(0) }
    val visibleRows = maxOf(categoryTotals.size, singleExpenses.size, placeTotals.size).coerceAtLeast(1)
    val pagerHeight = (84 + visibleRows * 46).dp
    if (transitionStyle == 0) {
        InteractiveCardPager(
            currentPage = currentPage,
            pageCount = 3,
            onPageChanged = { currentPage = it },
            modifier = Modifier.fillMaxWidth().height(pagerHeight)
        ) { page, incomingAnimationKey ->
            SpendingDestinationCard(
                page = page,
                categoryTotals = categoryTotals,
                singleExpenses = singleExpenses,
                placeTotals = placeTotals,
                periodLabel = periodLabel,
                periodOffset = periodOffset,
                animateIncomingRows = incomingAnimationKey != null,
                incomingAnimationKey = incomingAnimationKey,
                onRankClick = onRankClick
            )
        }
    } else {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(pagerHeight)
                .localPagerSwipe(currentPage, 3) {
                    currentPage = it
                    fadeTransitionSerial += 1
                },
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = analysisMainCardColor()),
        ) {
            AnimatedContent(
                targetState = currentPage,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    val movingForward = targetState > initialState
                    (slideInVertically(tween(250)) { height -> if (movingForward) height / 7 else -height / 7 } +
                        fadeIn(tween(190))) togetherWith
                        (slideOutVertically(tween(180)) { height -> if (movingForward) -height / 9 else height / 9 } +
                            fadeOut(tween(135)))
                },
                label = "destination_local_page"
            ) { page ->
                SpendingDestinationPageContent(
                    page = page,
                    categoryTotals = categoryTotals,
                    singleExpenses = singleExpenses,
                    placeTotals = placeTotals,
                    periodLabel = periodLabel,
                    periodOffset = periodOffset,
                    animateIncomingRows = true,
                    incomingAnimationKey = "fade:$fadeTransitionSerial:$page",
                    onRankClick = onRankClick
                )
            }
        }
    }
}

@Composable
private fun SpendingDestinationCard(
    page: Int,
    categoryTotals: List<Pair<String, Long>>,
    singleExpenses: List<LedgerEntry>,
    placeTotals: List<Pair<String, Long>>,
    periodLabel: String,
    periodOffset: Int,
    animateIncomingRows: Boolean,
    incomingAnimationKey: Any?,
    onRankClick: (page: Int, value: String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(22.dp),
        drawShadow = false,
        colors = CardDefaults.cardColors(containerColor = analysisMainCardColor()),
    ) {
        SpendingDestinationPageContent(
            page = page,
            categoryTotals = categoryTotals,
            singleExpenses = singleExpenses,
            placeTotals = placeTotals,
            periodLabel = periodLabel,
            periodOffset = periodOffset,
            animateIncomingRows = animateIncomingRows,
            incomingAnimationKey = incomingAnimationKey,
            onRankClick = onRankClick
        )
    }
}

@Composable
private fun SpendingDestinationPageContent(
    page: Int,
    categoryTotals: List<Pair<String, Long>>,
    singleExpenses: List<LedgerEntry>,
    placeTotals: List<Pair<String, Long>>,
    periodLabel: String,
    periodOffset: Int,
    animateIncomingRows: Boolean,
    incomingAnimationKey: Any?,
    onRankClick: (page: Int, value: String) -> Unit
) {
    val rows = when (page) {
        0 -> categoryTotals.map { (category, cents) ->
            SpendingDestinationRow(
                label = categoryOf(category).label,
                cents = cents,
                value = category
            )
        }
        1 -> singleExpenses.map { entry ->
            SpendingDestinationRow(
                label = "${shortDateLabel(entry.timestamp)} · ${entry.title}",
                cents = entry.amountCents,
                value = null
            )
        }
        else -> placeTotals.map { (place, cents) ->
            SpendingDestinationRow(label = "📍 $place", cents = cents, value = place)
        }
    }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        Text(
            text = when (page) {
                0 -> "分类消费排行"
                1 -> "单笔消费排行"
                else -> "店铺消费排行"
            },
            fontWeight = FontWeight.Bold
        )
        if (rows.isEmpty()) {
            Text(
                text = when (page) {
                    0 -> "${periodLabel}还没有分类消费"
                    1 -> "${periodLabel}还没有单笔消费"
                    else -> "给账单标注店铺后，会在这里汇总排行"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            val maximum = rows.maxOf { it.cents }.coerceAtLeast(1)
            rows.forEachIndexed { index, destinationRow ->
                val row: @Composable () -> Unit = {
                    SpendingDestinationRankRow(
                        index = index,
                        page = page,
                        maximum = maximum,
                        state = SpendingRankAnimationState(
                            periodOffset,
                            page,
                            destinationRow.label,
                            destinationRow.cents
                        ),
                        onClick = destinationRow.value?.let { value ->
                            { onRankClick(page, value) }
                        }
                    )
                }
                if (animateIncomingRows) {
                    CascadeReveal(
                        animationKey = "destination:$periodOffset:$page:$incomingAnimationKey",
                        order = index,
                        delayMillis = synchronizedRankDelay(index),
                        content = row
                    )
                } else {
                    row()
                }
            }
        }
    }
}

@Composable
private fun SpendingDestinationRankRow(
    index: Int,
    page: Int,
    maximum: Long,
    state: SpendingRankAnimationState,
    onClick: (() -> Unit)?
) {
    AnimatedContent(
        targetState = state,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick == null) Modifier else Modifier.clickable(onClick = onClick)),
        contentAlignment = Alignment.Center,
        transitionSpec = {
            val delayMillis = synchronizedRankDelay(index).toInt()
            if (targetState.periodOffset == initialState.periodOffset) {
                fadeIn(tween(180, delayMillis = delayMillis)) togetherWith
                    fadeOut(tween(120, delayMillis = delayMillis))
            } else {
                val movingForward = summaryAnimationPosition(targetState.periodOffset) >
                    summaryAnimationPosition(initialState.periodOffset)
                (slideInVertically(tween(240, delayMillis = delayMillis)) { height ->
                    if (movingForward) height / 8 else -height / 8
                } + fadeIn(tween(190, delayMillis = delayMillis))) togetherWith
                    (slideOutVertically(tween(170, delayMillis = delayMillis)) { height ->
                        if (movingForward) -height / 10 else height / 10
                    } + fadeOut(tween(120, delayMillis = delayMillis)))
            }
        },
        label = "spending_rank_${index + 1}"
    ) { animatedState ->
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(animatedState.label, fontWeight = FontWeight.SemiBold)
                Text("￥${formatMoney(animatedState.cents)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LinearProgressIndicator(
                progress = { animatedState.cents.toFloat() / maximum },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                color = when (page) {
                    0 -> MaterialTheme.colorScheme.primary
                    1 -> MaterialTheme.colorScheme.secondary
                    else -> MaterialTheme.colorScheme.tertiary
                },
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun KeywordStatisticsScreen(
    keyword: String,
    entries: List<LedgerEntry>,
    onBack: () -> Unit,
    onEntryClick: ((LedgerEntry) -> Unit)?
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("“$keyword”的记录", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .elasticVerticalOverscroll(),
            contentPadding = PaddingValues(start = 18.dp, top = 10.dp, end = 18.dp, bottom = 120.dp) + innerPadding,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            item {
                Text(
                    text = "共 ${entries.size} 笔与“$keyword”相关的记录",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            if (entries.isNotEmpty()) {
                items(entries.sortedByDescending { it.timestamp }, key = { it.id }) { entry ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = onEntryClick != null) { onEntryClick?.invoke(entry) },
                        shape = RoundedCornerShape(19.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(entry.title, fontWeight = FontWeight.Bold)
                                val detail = listOfNotNull(
                                    shortDateLabel(entry.timestamp),
                                    entry.placeName?.takeIf { it.isNotBlank() },
                                    categoryOf(entry.category).label.takeIf { entry.type == EntryType.EXPENSE }
                                ).joinToString(" · ")
                                if (detail.isNotBlank()) {
                                    Text(
                                        detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                formatSignedMoney(if (entry.type == EntryType.INCOME) entry.amountCents else -entry.amountCents),
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun shortDateLabel(timestamp: Long): String = Calendar.getInstance().run {
    timeInMillis = timestamp
    "${get(Calendar.MONTH) + 1}月${get(Calendar.DAY_OF_MONTH)}日"
}

internal fun keywordCandidates(
    entry: LedgerEntry,
    mergeSimilarExpenses: Boolean
): Set<String> = buildSet {
    listOfNotNull(entry.title, entry.placeName)
        .map(String::trim)
        .filter(String::isNotEmpty)
        .forEach { value ->
            add(if (mergeSimilarExpenses) normalizedExpenseKeyword(value) else value)
        }
}

internal fun keywordFrequency(
    entries: List<LedgerEntry>,
    mergeSimilarExpenses: Boolean
): List<Pair<String, Int>> = entries
    .asSequence()
    .flatMap { keywordCandidates(it, mergeSimilarExpenses).asSequence() }
    .groupingBy { it }
    .eachCount()
    .toList()
    .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })
    .take(5)

internal fun normalizedExpenseKeyword(rawTitle: String): String {
    val title = rawTitle.trim().replace(Regex("\\s+"), " ")
    val lower = title.lowercase()
    return when {
        "api" in lower -> "API"
        "食堂" in title -> "食堂"
        "炒饭" in title -> "炒饭"
        NOODLE_KEYWORDS.any(title::contains) || title.endsWith("面") -> "面"
        "奶茶" in title -> "奶茶"
        "咖啡" in title -> "咖啡"
        "话费" in title -> "话费"
        TAXI_KEYWORDS.any(title::contains) -> "打车"
        else -> title
    }
}

private val NOODLE_KEYWORDS = listOf(
    "炒面", "拉面", "烩面", "板面", "刀削面", "牛肉面", "炸酱面", "拌面", "凉面",
    "汤面", "泡面", "方便面", "热干面", "油泼面", "面条", "面馆"
)

private val TAXI_KEYWORDS = listOf("打车", "滴滴", "出租车", "网约车")

private enum class MonthSummaryKind { BALANCE, EXPENSE, INCOME }

internal const val ANNUAL_SUMMARY_OFFSET = -1
internal const val RECENT_30_DAYS_OFFSET = -2
private const val DAY_MILLIS = 24L * 60L * 60L * 1000L

private fun startOfLocalDay(timestamp: Long): Long = Calendar.getInstance().run {
    timeInMillis = timestamp
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
    timeInMillis
}

internal fun summaryOffsetAfterSwipe(
    currentOffset: Int,
    swipeRight: Boolean,
    recent30DaysEnabled: Boolean = false
): Int = when {
    swipeRight && currentOffset == ANNUAL_SUMMARY_OFFSET -> if (recent30DaysEnabled) RECENT_30_DAYS_OFFSET else 0
    swipeRight && currentOffset == RECENT_30_DAYS_OFFSET -> 1
    swipeRight -> (currentOffset + 1).coerceAtMost(119)
    currentOffset > 1 -> currentOffset - 1
    currentOffset == 1 -> if (recent30DaysEnabled) RECENT_30_DAYS_OFFSET else 0
    currentOffset == 0 -> if (recent30DaysEnabled) RECENT_30_DAYS_OFFSET else ANNUAL_SUMMARY_OFFSET
    currentOffset == RECENT_30_DAYS_OFFSET -> ANNUAL_SUMMARY_OFFSET
    else -> ANNUAL_SUMMARY_OFFSET
}

@Composable
private fun MonthSummaryCards(
    entries: List<LedgerEntry>,
    currentMonthStart: Long,
    monthOffset: Int,
    recent30DaysEnabled: Boolean,
    referenceTime: Long,
    onMonthOffsetChanged: (Int) -> Unit
) {
    var monthAnimationLocked by remember { mutableStateOf(false) }
    LaunchedEffect(monthOffset) {
        if (monthAnimationLocked) {
            delay(480)
            monthAnimationLocked = false
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(monthOffset, monthAnimationLocked) {
                var horizontalDistance = 0f
                detectHorizontalDragGestures(
                    onDragStart = { horizontalDistance = 0f },
                    onDragCancel = { horizontalDistance = 0f },
                    onDragEnd = {
                        if (!monthAnimationLocked) {
                            when {
                                horizontalDistance > 48.dp.toPx() -> {
                                    monthAnimationLocked = true
                                    onMonthOffsetChanged(summaryOffsetAfterSwipe(monthOffset, swipeRight = true, recent30DaysEnabled = recent30DaysEnabled))
                                }
                                horizontalDistance < -48.dp.toPx() && monthOffset != ANNUAL_SUMMARY_OFFSET -> {
                                    monthAnimationLocked = true
                                    onMonthOffsetChanged(summaryOffsetAfterSwipe(monthOffset, swipeRight = false, recent30DaysEnabled = recent30DaysEnabled))
                                }
                            }
                        }
                        horizontalDistance = 0f
                    },
                    onHorizontalDrag = { _, dragAmount -> horizontalDistance += dragAmount }
                )
            },
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AnimatedMonthSummaryLine(entries, currentMonthStart, monthOffset, referenceTime, MonthSummaryKind.BALANCE, delayMillis = 0)
        AnimatedMonthSummaryLine(entries, currentMonthStart, monthOffset, referenceTime, MonthSummaryKind.EXPENSE, delayMillis = 85)
        AnimatedMonthSummaryLine(entries, currentMonthStart, monthOffset, referenceTime, MonthSummaryKind.INCOME, delayMillis = 170)
    }
}

@Composable
private fun AnimatedMonthSummaryLine(
    entries: List<LedgerEntry>,
    currentMonthStart: Long,
    monthOffset: Int,
    referenceTime: Long,
    kind: MonthSummaryKind,
    delayMillis: Int
) {
    AnimatedContent(
        targetState = monthOffset,
        modifier = Modifier.softCardShadow(RoundedCornerShape(19.dp)),
        transitionSpec = {
            val movingToPast = summaryAnimationPosition(targetState) > summaryAnimationPosition(initialState)
            (slideInHorizontally(tween(280, delayMillis = delayMillis)) { width -> if (movingToPast) -width else width } +
                fadeIn(tween(180, delayMillis = delayMillis))) togetherWith
                (slideOutHorizontally(tween(220, delayMillis = delayMillis)) { width -> if (movingToPast) width else -width } +
                    fadeOut(tween(140, delayMillis = delayMillis)))
        },
        label = "month_summary_${kind.name.lowercase()}"
    ) { targetOffset ->
        val summary = remember(entries, currentMonthStart, targetOffset, referenceTime) {
            buildPeriodSummary(entries, currentMonthStart, targetOffset, referenceTime)
        }
        val (label, value) = when (kind) {
            MonthSummaryKind.BALANCE -> summary.label to formatSignedMoney(summary.balance)
            MonthSummaryKind.EXPENSE -> "支出" to "￥-${formatMoney(summary.expense)}"
            MonthSummaryKind.INCOME -> "收入" to "￥+${formatMoney(summary.income)}"
        }
        MonthSummaryLineCard(label = label, value = value, kind = kind)
    }
}

private fun summaryAnimationPosition(offset: Int): Int = when (offset) {
    ANNUAL_SUMMARY_OFFSET -> 0
    RECENT_30_DAYS_OFFSET, 0 -> 1
    else -> offset + 1
}

@Composable
private fun MonthSummaryLineCard(label: String, value: String, kind: MonthSummaryKind) {
    val surface = MaterialTheme.colorScheme.surface
    val backgroundColor = when (kind) {
        MonthSummaryKind.BALANCE -> analysisBalanceContainer(MaterialTheme.colorScheme)
        MonthSummaryKind.EXPENSE -> lerp(surface, MaterialTheme.colorScheme.tertiaryContainer, 0.52f)
        MonthSummaryKind.INCOME -> lerp(surface, MaterialTheme.colorScheme.secondaryContainer, 0.52f)
    }
    Card(
        modifier = Modifier.fillMaxWidth().height(56.dp),
        shape = RoundedCornerShape(19.dp),
        drawShadow = false,
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 17.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
        }
    }
}

internal fun buildPeriodSummary(
    entries: List<LedgerEntry>,
    currentMonthStart: Long,
    offset: Int,
    referenceTime: Long = System.currentTimeMillis()
): PeriodSummary {
    val timestamp = if (offset < 0) currentMonthStart else moveMonth(currentMonthStart, -offset)
    val key = monthKey(timestamp)
    val year = calendarYear(timestamp)
    val periodEntries = when (offset) {
        ANNUAL_SUMMARY_OFFSET -> entries.filter { calendarYear(it.timestamp) == year }
        RECENT_30_DAYS_OFFSET -> {
            val start = startOfLocalDay(referenceTime) - 29L * DAY_MILLIS
            entries.filter { it.timestamp in start..referenceTime }
        }
        else -> entries.filter { monthKey(it.timestamp) == key }
    }
    val expense = periodEntries.filter { it.type == EntryType.EXPENSE }.sumOf { it.amountCents }
    val income = periodEntries.filter { it.type == EntryType.INCOME }.sumOf { it.amountCents }
    return PeriodSummary(
        label = when (offset) {
            ANNUAL_SUMMARY_OFFSET -> "本年度结余"
            RECENT_30_DAYS_OFFSET -> "最近结余"
            0 -> "本月结余"
            else -> "${monthBookLabel(key)}结余"
        },
        balance = income - expense,
        expense = expense,
        income = income
    )
}

@Composable
private fun ExpenseRhythmPager(
    values: List<Long>,
    categorySeries: List<CategoryRhythmSeries>,
    observedUnits: Int,
    expense: Long,
    annual: Boolean
) {
    var currentPage by rememberSaveable { mutableIntStateOf(0) }
    var selectedBarLabel by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(currentPage, values, categorySeries) { selectedBarLabel = null }
    val sharedCategoryMaximum = remember(categorySeries) {
        categorySeries.flatMap { it.values }.maxOrNull()?.coerceAtLeast(1L) ?: 1L
    }
    InteractiveCardPager(
        currentPage = currentPage,
        pageCount = 2,
        onPageChanged = { currentPage = it },
        modifier = Modifier.fillMaxWidth().height(276.dp)
    ) { page, _ ->
        Card(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(22.dp),
            drawShadow = false,
            colors = CardDefaults.cardColors(containerColor = analysisMainCardColor())
        ) {
            ExpenseRhythmPageContent(
                page = page,
                values = values,
                categorySeries = categorySeries,
                sharedCategoryMaximum = sharedCategoryMaximum,
                observedUnits = observedUnits,
                expense = expense,
                annual = annual,
                selectedBarLabel = selectedBarLabel.takeIf { page == currentPage },
                onBarSelected = { selectedBarLabel = it },
                onResetSelection = { selectedBarLabel = null }
            )
        }
    }
}

@Composable
private fun ExpenseRhythmPageContent(
    page: Int,
    values: List<Long>,
    categorySeries: List<CategoryRhythmSeries>,
    sharedCategoryMaximum: Long,
    observedUnits: Int,
    expense: Long,
    annual: Boolean,
    selectedBarLabel: String?,
    onBarSelected: (String) -> Unit,
    onResetSelection: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = if (page == 0) Arrangement.SpaceBetween else Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = if (page == 0) "全部支出" else "标记消费",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
        )
        if (page == 0) {
            DailyExpenseChart(values) { index, cents ->
                onBarSelected("${index + 1}${if (annual) "月" else "日"} · ¥${formatMoney(cents)}")
            }
        } else {
            val colors = listOf(
                MaterialTheme.colorScheme.primary,
                MaterialTheme.colorScheme.tertiary,
                MaterialTheme.colorScheme.secondary,
                MaterialTheme.colorScheme.error
            )
            categorySeries.take(4).forEachIndexed { index, series ->
                val category = categoryOf(series.category)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CuteMarkerIcon(expenseCuteMarkerKey(series.category), Modifier.size(19.dp))
                            Text(
                                category.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            "¥${formatMoney(series.values.sum())}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    CategoryDailyBars(
                        values = series.values,
                        color = colors[index % colors.size],
                        sharedMaximum = sharedCategoryMaximum
                    ) { unitIndex, cents ->
                        onBarSelected("${unitIndex + 1}${if (annual) "月" else "日"} · ${category.label} ¥${formatMoney(cents)}")
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (annual) "1月" else "1日",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline
            )
            Text(
                selectedBarLabel ?: if (page == 0) {
                    "${if (annual) "月" else "日"}均 ¥${formatMoney(if (observedUnits > 0) expense / observedUnits else 0)}"
                } else {
                    "点按柱条查看当天金额"
                },
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = selectedBarLabel != null, onClick = onResetSelection)
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                "$observedUnits${if (annual) "月" else "日"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
}

@Composable
private fun CategoryDailyBars(
    values: List<Long>,
    color: androidx.compose.ui.graphics.Color,
    sharedMaximum: Long,
    onBarClick: (Int, Long) -> Unit
) {
    val emptyColor = color.copy(alpha = 0.09f)
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(21.dp)
            .pointerInput(values) {
                detectTapGestures { position ->
                    if (values.isNotEmpty()) {
                        val index = ((position.x / size.width) * values.size)
                            .toInt()
                            .coerceIn(0, values.lastIndex)
                        onBarClick(index, values[index])
                    }
                }
            }
    ) {
        if (values.isEmpty()) return@Canvas
        val gap = 3.dp.toPx()
        val width = ((size.width - gap * (values.size - 1)) / values.size).coerceAtLeast(2.dp.toPx())
        values.forEachIndexed { index, value ->
            // Every category uses the same linear scale. A larger monthly total
            // therefore cannot look shorter merely because it had a different peak.
            val ratio = (value.toDouble() / sharedMaximum.toDouble()).toFloat()
            val height = if (value == 0L) 2.dp.toPx() else (size.height * ratio).coerceAtLeast(2.dp.toPx())
            drawRoundRect(
                color = if (value == 0L) emptyColor else color.copy(alpha = 0.72f),
                topLeft = Offset(index * (width + gap), size.height - height),
                size = Size(width, height),
                cornerRadius = CornerRadius(width / 2, width / 2)
            )
        }
    }
}

@Composable
private fun DailyExpenseChart(values: List<Long>, onBarClick: (Int, Long) -> Unit) {
    val barColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
    val emptyColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(104.dp)
            .pointerInput(values) {
                detectTapGestures { position ->
                    if (values.isNotEmpty()) {
                        val index = ((position.x / size.width) * values.size)
                            .toInt()
                            .coerceIn(0, values.lastIndex)
                        onBarClick(index, values[index])
                    }
                }
            }
    ) {
        val maximum = values.maxOrNull()?.coerceAtLeast(1) ?: 1
        val gap = 3.dp.toPx()
        val width = ((size.width - gap * (values.size - 1)) / values.size).coerceAtLeast(2.dp.toPx())
        values.forEachIndexed { index, value ->
            // Imported账单里常有房租、学费等单日大额记录。使用平方根刻度
            // 保留真实高低关系，同时避免一个离群值把其他日期压成看不见的小点。
            val ratio = sqrt(value.toDouble() / maximum.toDouble()).toFloat()
            val height = if (value == 0L) 4.dp.toPx() else (size.height * ratio).coerceAtLeast(8.dp.toPx())
            drawRoundRect(
                color = if (value == 0L) emptyColor else barColor,
                topLeft = Offset(index * (width + gap), size.height - height),
                size = Size(width, height),
                cornerRadius = CornerRadius(width / 2, width / 2)
            )
        }
    }
}

private fun startOfMonth(timestamp: Long): Long = Calendar.getInstance().run {
    timeInMillis = timestamp
    set(Calendar.DAY_OF_MONTH, 1)
    set(Calendar.HOUR_OF_DAY, 12)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
    timeInMillis
}

private fun calendarYear(timestamp: Long): Int = Calendar.getInstance().run {
    timeInMillis = timestamp
    get(Calendar.YEAR)
}

private fun isInYearThroughMonthDay(timestamp: Long, year: Int, throughMonth: Int, throughDay: Int): Boolean =
    Calendar.getInstance().run {
        timeInMillis = timestamp
        get(Calendar.YEAR) == year && (
            get(Calendar.MONTH) < throughMonth ||
                (get(Calendar.MONTH) == throughMonth && get(Calendar.DAY_OF_MONTH) <= throughDay)
            )
    }

private fun moveMonth(timestamp: Long, amount: Int): Long = Calendar.getInstance().run {
    timeInMillis = timestamp
    add(Calendar.MONTH, amount)
    timeInMillis
}

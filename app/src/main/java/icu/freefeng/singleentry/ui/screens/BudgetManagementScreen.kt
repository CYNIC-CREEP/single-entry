package icu.freefeng.singleentry.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import icu.freefeng.singleentry.data.AppPreferences
import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.LedgerEntry
import icu.freefeng.singleentry.data.budgetForMonth
import icu.freefeng.singleentry.ui.HomePageSettleSpec
import icu.freefeng.singleentry.ui.LedgerControlShape
import icu.freefeng.singleentry.ui.SettingsScaffold as Scaffold
import icu.freefeng.singleentry.ui.elasticVerticalOverscroll
import icu.freefeng.singleentry.ui.formatMoney
import icu.freefeng.singleentry.ui.plus
import icu.freefeng.singleentry.ui.ledgerPagePadding
import icu.freefeng.singleentry.ui.softCardShadow
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

private enum class BudgetField(val page: Int) {
    MonthlyExpense(0), MonthlyIncome(0), AverageExpense(1), AverageIncome(1)
}

private val BudgetInputPattern = Regex("\\d{0,8}(\\.\\d{0,2})?")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetManagementScreen(
    entries: List<LedgerEntry>,
    preferences: AppPreferences,
    onBack: () -> Unit,
    onPreferencesChanged: (AppPreferences) -> Unit
) {
    val currentMonth = remember { YearMonth.now() }
    var selectedMonthKey by rememberSaveable { mutableStateOf(currentMonth.toString()) }
    val selectedMonth = remember(selectedMonthKey) { YearMonth.parse(selectedMonthKey) }
    val effectiveBudget = preferences.budgetForMonth(selectedMonth)
    val hasExpenseOverride = preferences.monthlyBudgetByMonth[selectedMonthKey]?.isFinite() == true
    val hasIncomeOverride = preferences.monthlyIncomeTargetByMonth[selectedMonthKey]?.isFinite() == true
    var expenseDraft by rememberSaveable(selectedMonthKey) { mutableStateOf<String?>(null) }
    var incomeDraft by rememberSaveable(selectedMonthKey) { mutableStateOf<String?>(null) }
    var averageExpenseDraft by rememberSaveable { mutableStateOf<String?>(null) }
    var averageIncomeDraft by rememberSaveable { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<BudgetField?>(null) }
    val pager = rememberPagerState { 2 }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    fun finishEditing() {
        editing = null
        keyboard?.hide()
        focusManager.clearFocus()
    }

    LaunchedEffect(pager.settledPage) {
        if (editing?.page?.let { it != pager.settledPage } == true) finishEditing()
    }

    val monthTotals = remember(entries, selectedMonthKey) {
        totalsForMonth(entries, selectedMonth)
    }
    val actualExpense = monthTotals.first
    val actualIncome = monthTotals.second
    val budgetCents = (effectiveBudget.expenseBudget * 100).toLong()
    val targetCents = (effectiveBudget.incomeTarget * 100).toLong()
    val expenseStatus = when {
        budgetCents == 0L && hasExpenseOverride -> "已设为 ¥0.00"
        budgetCents <= 0 -> "还没有设置支出预算"
        actualExpense > budgetCents -> "已超支 ¥${formatMoney(actualExpense - budgetCents)}"
        actualExpense >= budgetCents * 8 / 10 -> "预算已使用 ${(actualExpense * 100 / budgetCents).coerceAtMost(999)}%"
        else -> "剩余 ¥${formatMoney(budgetCents - actualExpense)}"
    }
    val incomeStatus = when {
        targetCents == 0L && hasIncomeOverride -> "已设为 ¥0.00"
        targetCents <= 0 -> "还没有设置收入预算"
        actualIncome >= targetCents -> "收入预算已达成"
        else -> "还差 ¥${formatMoney(targetCents - actualIncome)}"
    }

    fun saveBudget(field: BudgetField, amount: Double) {
        val updated = when (field) {
            BudgetField.MonthlyExpense -> preferences.copy(
                monthlyBudgetByMonth = preferences.monthlyBudgetByMonth + (selectedMonthKey to amount)
            )
            BudgetField.MonthlyIncome -> preferences.copy(
                monthlyIncomeTargetByMonth = preferences.monthlyIncomeTargetByMonth + (selectedMonthKey to amount)
            )
            BudgetField.AverageExpense -> preferences.copy(monthlyBudget = amount)
            BudgetField.AverageIncome -> preferences.copy(monthlyIncomeTarget = amount)
        }
        onPreferencesChanged(updated)
        when (field) {
            BudgetField.MonthlyExpense -> expenseDraft = null
            BudgetField.MonthlyIncome -> incomeDraft = null
            BudgetField.AverageExpense -> averageExpenseDraft = null
            BudgetField.AverageIncome -> averageIncomeDraft = null
        }
        finishEditing()
    }

    fun moveSelectedMonth(months: Long) {
        val candidate = selectedMonth.plusMonths(months)
        if (!candidate.isAfter(currentMonth)) {
            finishEditing()
            selectedMonthKey = candidate.toString()
        }
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("每月预算", fontWeight = FontWeight.Bold) },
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
            modifier = Modifier
                .fillMaxSize()
                .elasticVerticalOverscroll(),
            contentPadding = ledgerPagePadding(top = 4.dp, bottom = 24.dp) + padding,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                BudgetOverview(
                    entries = entries,
                    month = selectedMonth,
                    currentMonth = currentMonth,
                    expenseStatus = expenseStatus,
                    incomeStatus = incomeStatus,
                    onMoveMonth = ::moveSelectedMonth
                )
            }
            item {
                val shape = MaterialTheme.shapes.large
                Card(
                    modifier = Modifier.fillMaxWidth().softCardShadow(shape),
                    shape = shape,
                    colors = CardDefaults.cardColors(containerColor = budgetCardColor(0.38f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    HorizontalPager(
                        state = pager,
                        modifier = Modifier.fillMaxWidth(),
                        overscrollEffect = null,
                        flingBehavior = PagerDefaults.flingBehavior(
                            state = pager,
                            snapAnimationSpec = HomePageSettleSpec
                        )
                    ) { page ->
                        val average = page == 1
                        val expenseField = if (average) BudgetField.AverageExpense else BudgetField.MonthlyExpense
                        val incomeField = if (average) BudgetField.AverageIncome else BudgetField.MonthlyIncome
                        BudgetInputPanel(
                            title = if (average) "平均预算" else "${monthPrefix(selectedMonth, currentMonth)}预算",
                            page = page
                        ) {
                            BudgetTextField(
                                amount = if (average) preferences.monthlyBudget else effectiveBudget.expenseBudget,
                                zeroIsConfigured = average || hasExpenseOverride,
                                draft = if (average) averageExpenseDraft else expenseDraft,
                                label = if (average) "平均支出预算" else "支出预算",
                                editing = editing == expenseField,
                                onEdit = { editing = expenseField },
                                onDraftChanged = { if (average) averageExpenseDraft = it else expenseDraft = it },
                                onSave = { saveBudget(expenseField, it) },
                                onFinishEditing = ::finishEditing
                            )
                            BudgetTextField(
                                amount = if (average) preferences.monthlyIncomeTarget else effectiveBudget.incomeTarget,
                                zeroIsConfigured = average || hasIncomeOverride,
                                draft = if (average) averageIncomeDraft else incomeDraft,
                                label = if (average) "平均收入预算" else "收入预算",
                                editing = editing == incomeField,
                                onEdit = { editing = incomeField },
                                onDraftChanged = { if (average) averageIncomeDraft = it else incomeDraft = it },
                                onSave = { saveBudget(incomeField, it) },
                                onFinishEditing = ::finishEditing
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetInputPanel(
    title: String,
    page: Int,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 3.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(2) { index ->
                    Box(
                        Modifier.size(6.dp).background(
                            color = if (index == page) MaterialTheme.colorScheme.primary else
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                            shape = CircleShape
                        )
                    )
                }
            }
        }
        content()
    }
}

@Composable
private fun BudgetTextField(
    amount: Double,
    zeroIsConfigured: Boolean,
    draft: String?,
    label: String,
    editing: Boolean,
    onEdit: () -> Unit,
    onDraftChanged: (String) -> Unit,
    onSave: (Double) -> Unit,
    onFinishEditing: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val changedAmount = changedBudgetAmount(draft, amount, zeroIsConfigured)
    val displayedValue = draft ?: amount.takeIf { zeroIsConfigured || it > 0.0 }
        ?.let(::formatBudgetInput).orEmpty()
    val amountStyle = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurface)

    LaunchedEffect(editing) {
        if (editing) {
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }

    Surface(
        shape = LedgerControlShape,
        color = lerp(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.primaryContainer, 0.12f),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .then(if (editing) Modifier else Modifier.clickable(onClickLabel = "编辑$label", onClick = onEdit))
                    .padding(start = 15.dp, top = 8.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (editing) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("¥ ", style = amountStyle)
                        BasicTextField(
                            value = displayedValue,
                            onValueChange = { if (BudgetInputPattern.matches(it)) onDraftChanged(it) },
                            modifier = Modifier.weight(1f)
                                .focusRequester(focusRequester)
                                .semantics { contentDescription = label },
                            singleLine = true,
                            textStyle = amountStyle,
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { onFinishEditing() })
                        )
                    }
                } else if (displayedValue.isNotBlank()) {
                    Text("¥ $displayedValue", style = amountStyle)
                }
            }
            if (changedAmount != null) {
                IconButton(onClick = { onSave(changedAmount) }) {
                    Icon(Icons.Rounded.Check, "保存$label", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

internal fun changedBudgetAmount(
    draft: String?,
    committed: Double,
    zeroIsConfigured: Boolean = true,
): Double? {
    if (draft == null || !BudgetInputPattern.matches(draft)) return null
    val parsed = if (draft.isEmpty()) 0.0 else draft.toDoubleOrNull() ?: return null
    val displayedAmount = formatBudgetInput(committed).toDoubleOrNull() ?: 0.0
    // Typing zero can commit a month override even when its current fallback is zero.
    val createsZeroOverride = !zeroIsConfigured && parsed == 0.0 && draft.isNotEmpty()
    return parsed.takeIf { createsZeroOverride || it != displayedAmount }
}

@Composable
private fun BudgetOverview(
    entries: List<LedgerEntry>,
    month: YearMonth,
    currentMonth: YearMonth,
    expenseStatus: String,
    incomeStatus: String,
    onMoveMonth: (Long) -> Unit
) {
    val moveMonth by rememberUpdatedState(onMoveMonth)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        val textMeasurer = rememberTextMeasurer()
        val labelStyle = MaterialTheme.typography.labelSmall
        val amountStyle = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
        val statusStyle = MaterialTheme.typography.bodySmall
        val width = maxWidth
        val tileWidth = ((width - 40.dp) / 3f).coerceAtLeast(1.dp)
        val totals = remember(entries, month) { totalsForMonth(entries, month) }
        val items = monthSummaryItems(month, currentMonth, totals)
        val tileWidthPx = with(density) { tileWidth.roundToPx().coerceAtLeast(1) }
        val fits = items.all { (label, amount) ->
            textMeasurer.measure(label, labelStyle, maxLines = 1, softWrap = false).size.width <= tileWidthPx &&
                textMeasurer.measure(amount, amountStyle, maxLines = 1, softWrap = false).size.width <= tileWidthPx
        }
        val summaryHeight = if (fits) {
            val labelHeight = items.maxOf { textMeasurer.measure(it.first, labelStyle).size.height }
            val amountHeight = items.maxOf { textMeasurer.measure(it.second, amountStyle).size.height }
            with(density) { (labelHeight + amountHeight).toDp() } + 18.dp
        } else {
            val labelWidth = with(density) { ((width - 28.dp) / 2f).roundToPx().coerceAtLeast(1) }
            val maxTextWidth = Constraints(maxWidth = labelWidth)
            val linesHeight = items.sumOf { (label, amount) ->
                maxOf(
                    textMeasurer.measure(label, labelStyle, constraints = maxTextWidth).size.height,
                    textMeasurer.measure(amount, amountStyle, constraints = maxTextWidth).size.height
                )
            }
            with(density) { linesHeight.toDp() } + 24.dp
        }
        val statusWidth = with(density) { (width - 68.dp).roundToPx().coerceAtLeast(1) }
        val statusHeight = listOf(expenseStatus, incomeStatus).maxOf { status ->
            textMeasurer.measure(status, statusStyle, constraints = Constraints(maxWidth = statusWidth)).size.height
        }
        val cardHeight = maxOf(56.dp, summaryHeight, with(density) { statusHeight.toDp() } + 16.dp)
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            val shape = MaterialTheme.shapes.large
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .softCardShadow(shape)
                    .pointerInput(month, currentMonth) {
                        var dragDistance = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { dragDistance = 0f },
                            onDragCancel = { dragDistance = 0f },
                            onDragEnd = {
                                when {
                                    dragDistance > 48.dp.toPx() -> moveMonth(-1)
                                    dragDistance < -48.dp.toPx() && month.isBefore(currentMonth) -> moveMonth(1)
                                }
                            },
                            onHorizontalDrag = { _, delta -> dragDistance += delta }
                        )
                    },
                shape = shape,
                colors = CardDefaults.cardColors(containerColor = budgetCardColor(0.46f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                AnimatedContent(
                    targetState = month,
                    transitionSpec = {
                        val direction = if (targetState.isBefore(initialState)) -1 else 1
                        (slideInHorizontally(tween(280)) { direction * it / 2 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(280)) { -direction * it / 2 } + fadeOut(tween(180)))
                    },
                    label = "budget_month_overview"
                ) { targetMonth ->
                    val targetTotals = remember(entries, targetMonth) { totalsForMonth(entries, targetMonth) }
                    BudgetSummaryTiles(monthSummaryItems(targetMonth, currentMonth, targetTotals), fits, cardHeight)
                }
            }
            BudgetHintCard("支出", expenseStatus, cardHeight)
            BudgetHintCard("收入", incomeStatus, cardHeight)
        }
    }
}

private fun monthSummaryItems(month: YearMonth, currentMonth: YearMonth, totals: Pair<Long, Long>): List<Pair<String, String>> {
    val prefix = monthPrefix(month, currentMonth)
    return listOf(
        "${prefix}结余" to "¥${formatMoney(totals.second - totals.first)}",
        "${prefix}支出" to "¥${formatMoney(-totals.first)}",
        "${prefix}收入" to "¥${formatMoney(totals.second)}"
    )
}

@Composable
private fun BudgetSummaryTiles(items: List<Pair<String, String>>, horizontally: Boolean, cardHeight: Dp) {
    if (horizontally) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = cardHeight).padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { (label, amount) ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    BudgetSummaryLabel(label, textAlign = TextAlign.Center)
                    BudgetSummaryAmount(amount, textAlign = TextAlign.Center)
                }
            }
        }
    } else {
        Column(
            Modifier.fillMaxWidth().heightIn(min = cardHeight).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp, alignment = Alignment.CenterVertically)
        ) {
            items.forEach { (label, amount) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BudgetSummaryLabel(label, Modifier.weight(1f))
                    BudgetSummaryAmount(amount, Modifier.weight(1f), textAlign = TextAlign.End)
                }
            }
        }
    }
}

@Composable
private fun BudgetSummaryLabel(
    value: String,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Start
) {
    Text(
        value, modifier,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = textAlign
    )
}

@Composable
private fun BudgetSummaryAmount(
    value: String,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Start
) {
    Text(
        value, modifier,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = textAlign
    )
}

@Composable
private fun BudgetHintCard(title: String, status: String, cardHeight: Dp) {
    val shape = MaterialTheme.shapes.large
    Surface(
        modifier = Modifier.fillMaxWidth().softCardShadow(shape),
        shape = shape,
        color = budgetCardColor(0.30f),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = cardHeight).padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                status,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End
            )
        }
    }
}

@Composable
private fun budgetCardColor(emphasis: Float): Color = lerp(
    MaterialTheme.colorScheme.surface,
    MaterialTheme.colorScheme.primaryContainer,
    emphasis.coerceIn(0f, 1f),
)

private fun totalsForMonth(entries: List<LedgerEntry>, month: YearMonth): Pair<Long, Long> {
    val zone = ZoneId.systemDefault()
    val monthEntries = entries.filter { entry ->
        YearMonth.from(Instant.ofEpochMilli(entry.timestamp).atZone(zone)) == month
    }
    return monthEntries.filter { it.type == EntryType.EXPENSE }.sumOf { it.amountCents } to
        monthEntries.filter { it.type == EntryType.INCOME }.sumOf { it.amountCents }
}

private fun monthPrefix(month: YearMonth, currentMonth: YearMonth): String = when {
    month == currentMonth -> "本月"
    month.year == currentMonth.year -> "${month.monthValue}月"
    else -> "${month.year}年${month.monthValue}月"
}

private fun formatBudgetInput(value: Double): String {
    if (value < 0.0 || !value.isFinite()) return ""
    return String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
}

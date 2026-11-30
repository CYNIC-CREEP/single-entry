package icu.freefeng.singleentry.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import icu.freefeng.singleentry.ui.LedgerControlShape
import icu.freefeng.singleentry.ui.SettingsScaffold as Scaffold
import icu.freefeng.singleentry.ui.plus
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import icu.freefeng.singleentry.data.AppPreferences
import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.LedgerEntry
import icu.freefeng.singleentry.data.budgetForMonth
import icu.freefeng.singleentry.ui.elasticVerticalOverscroll
import icu.freefeng.singleentry.ui.formatMoney
import icu.freefeng.singleentry.ui.softCardShadow
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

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
    var expenseBudget by rememberSaveable {
        mutableStateOf(formatBudgetInput(effectiveBudget.expenseBudget))
    }
    var incomeTarget by rememberSaveable {
        mutableStateOf(formatBudgetInput(effectiveBudget.incomeTarget))
    }
    var averageExpenseBudget by rememberSaveable {
        mutableStateOf(formatBudgetInput(preferences.monthlyBudget))
    }
    var averageIncomeTarget by rememberSaveable {
        mutableStateOf(formatBudgetInput(preferences.monthlyIncomeTarget))
    }

    LaunchedEffect(
        selectedMonthKey,
        preferences.monthlyBudget,
        preferences.monthlyIncomeTarget,
        preferences.monthlyBudgetByMonth,
        preferences.monthlyIncomeTargetByMonth
    ) {
        val monthBudget = preferences.budgetForMonth(selectedMonth)
        expenseBudget = formatBudgetInput(monthBudget.expenseBudget)
        incomeTarget = formatBudgetInput(monthBudget.incomeTarget)
        averageExpenseBudget = formatBudgetInput(preferences.monthlyBudget)
        averageIncomeTarget = formatBudgetInput(preferences.monthlyIncomeTarget)
    }

    val monthTotals = remember(entries, selectedMonthKey) {
        totalsForMonth(entries, selectedMonth)
    }
    val actualExpense = monthTotals.first
    val actualIncome = monthTotals.second
    val budgetCents = (expenseBudget.toDoubleOrNull()?.times(100))?.toLong() ?: 0L
    val targetCents = (incomeTarget.toDoubleOrNull()?.times(100))?.toLong() ?: 0L
    val expenseStatus = when {
        budgetCents <= 0 -> "还没有设置支出预算"
        actualExpense > budgetCents -> "已超支 ¥${formatMoney(actualExpense - budgetCents)}"
        actualExpense >= budgetCents * 8 / 10 -> "预算已使用 ${(actualExpense * 100 / budgetCents).coerceAtMost(999)}%"
        else -> "剩余 ¥${formatMoney(budgetCents - actualExpense)}"
    }
    val incomeStatus = when {
        targetCents <= 0 -> "还没有设置收入预算"
        actualIncome >= targetCents -> "收入预算已达成"
        else -> "还差 ¥${formatMoney(targetCents - actualIncome)}"
    }

    fun saveExpense(value: String) {
        val parsed = value.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        onPreferencesChanged(
            preferences.copy(
            monthlyBudgetByMonth = preferences.monthlyBudgetByMonth + (selectedMonthKey to parsed)
            )
        )
    }

    fun saveIncome(value: String) {
        val parsed = value.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        onPreferencesChanged(
            preferences.copy(
                monthlyIncomeTargetByMonth =
                    preferences.monthlyIncomeTargetByMonth + (selectedMonthKey to parsed)
            )
        )
    }

    fun saveAverageExpense(value: String) {
        val parsed = value.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        onPreferencesChanged(preferences.copy(monthlyBudget = parsed))
    }

    fun saveAverageIncome(value: String) {
        val parsed = value.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        onPreferencesChanged(preferences.copy(monthlyIncomeTarget = parsed))
    }

    fun moveSelectedMonth(months: Long) {
        val candidate = selectedMonth.plusMonths(months)
        if (!candidate.isAfter(currentMonth)) selectedMonthKey = candidate.toString()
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
            contentPadding = PaddingValues(18.dp, 4.dp, 18.dp, 24.dp) + padding,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                var horizontalDistance = 0f
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .softCardShadow(MaterialTheme.shapes.large)
                        .pointerInput(selectedMonthKey) {
                            detectHorizontalDragGestures(
                                onDragStart = { horizontalDistance = 0f },
                                onDragCancel = { horizontalDistance = 0f },
                                onDragEnd = {
                                    when {
                                        horizontalDistance > 48.dp.toPx() -> moveSelectedMonth(-1)
                                        horizontalDistance < -48.dp.toPx() &&
                                            selectedMonth.isBefore(currentMonth) -> moveSelectedMonth(1)
                                    }
                                    horizontalDistance = 0f
                                },
                                onHorizontalDrag = { _, amount -> horizontalDistance += amount }
                            )
                        },
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = budgetCardColor(0.46f)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    AnimatedContent(
                        targetState = selectedMonthKey,
                        transitionSpec = {
                            val movingToPast = YearMonth.parse(targetState)
                                .isBefore(YearMonth.parse(initialState))
                            if (movingToPast) {
                                (slideInHorizontally(tween(280)) { -it / 2 } + fadeIn(tween(220))) togetherWith
                                    (slideOutHorizontally(tween(280)) { it / 2 } + fadeOut(tween(180)))
                            } else {
                                (slideInHorizontally(tween(280)) { it / 2 } + fadeIn(tween(220))) togetherWith
                                    (slideOutHorizontally(tween(280)) { -it / 2 } + fadeOut(tween(180)))
                            }
                        },
                        label = "budget_month_overview"
                    ) { targetKey ->
                        val targetMonth = YearMonth.parse(targetKey)
                        val totals = totalsForMonth(entries, targetMonth)
                        val prefix = monthPrefix(targetMonth, currentMonth)
                        BudgetSummaryTiles(listOf(
                            "${prefix}结余" to (totals.second - totals.first),
                            "${prefix}支出" to -totals.first,
                            "${prefix}收入" to totals.second
                        ))
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BudgetHintCard(
                        title = "支出",
                        status = expenseStatus,
                        modifier = Modifier.weight(1f)
                    )
                    BudgetHintCard(
                        title = "收入",
                        status = incomeStatus,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                Text(
                    "${monthPrefix(selectedMonth, currentMonth)}预算",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            item {
                BudgetInputCard(
                    expenseValue = expenseBudget,
                    incomeValue = incomeTarget,
                    onExpenseChanged = {
                        expenseBudget = it
                        saveExpense(it)
                    },
                    onIncomeChanged = {
                        incomeTarget = it
                        saveIncome(it)
                    }
                )
            }
            item {
                Text(
                    "平均预算",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            item {
                BudgetInputCard(
                    expenseValue = averageExpenseBudget,
                    incomeValue = averageIncomeTarget,
                    expenseLabel = "平均支出预算",
                    incomeLabel = "平均收入预算",
                    onExpenseChanged = {
                        averageExpenseBudget = it
                        saveAverageExpense(it)
                    },
                    onIncomeChanged = {
                        averageIncomeTarget = it
                        saveAverageIncome(it)
                    }
                )
            }
        }
    }
}

@Composable
private fun BudgetInputCard(
    expenseValue: String,
    incomeValue: String,
    onExpenseChanged: (String) -> Unit,
    onIncomeChanged: (String) -> Unit,
    expenseLabel: String = "支出预算",
    incomeLabel: String = "收入预算"
) {
    Card(
        modifier = Modifier.fillMaxWidth().softCardShadow(MaterialTheme.shapes.large),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = budgetCardColor(0.38f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BudgetTextField(
                value = expenseValue,
                label = expenseLabel,
                onValueChange = onExpenseChanged
            )
            BudgetTextField(
                value = incomeValue,
                label = incomeLabel,
                onValueChange = onIncomeChanged
            )
        }
    }
}

@Composable
private fun BudgetTextField(
    value: String,
    label: String,
    onValueChange: (String) -> Unit
) {
    var editing by rememberSaveable(label) { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(editing) {
        if (editing) {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    OutlinedTextField(
        value = value,
        onValueChange = {
            if (editing && it.matches(Regex("\\d{0,8}(\\.\\d{0,2})?"))) onValueChange(it)
        },
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .onFocusChanged { state ->
                if (!state.isFocused && editing) editing = false
            },
        label = { Text(label) },
        prefix = { Text("¥ ") },
        singleLine = true,
        readOnly = !editing,
        trailingIcon = {
            IconButton(onClick = { editing = true }) {
                Icon(
                    Icons.Rounded.Edit,
                    contentDescription = "修改$label",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Decimal,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(
            onDone = {
                editing = false
                keyboardController?.hide()
                focusManager.clearFocus()
            }
        ),
        shape = LedgerControlShape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.42f),
            focusedTrailingIconColor = MaterialTheme.colorScheme.primary,
            unfocusedTrailingIconColor = MaterialTheme.colorScheme.primary
        )
    )
}

@Composable
private fun BudgetSummaryTiles(items: List<Pair<String, Long>>) {
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall
    val amountStyle = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxWidth().padding(11.dp)) {
        val availableTextWidth = with(density) {
            ((maxWidth - 16.dp) / 3f - 18.dp).roundToPx()
        }
        val fitsInRow = items.all { (label, cents) ->
            textMeasurer.measure(label, style = labelStyle, maxLines = 1, softWrap = false).size.width <= availableTextWidth &&
                textMeasurer.measure("¥${formatMoney(cents)}", style = amountStyle, maxLines = 1, softWrap = false).size.width <= availableTextWidth
        }
        if (fitsInRow) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEach { (label, cents) ->
                    BudgetSummaryTile(label, cents, Modifier.weight(1f))
                }
            }
        } else {
            Column(Modifier.fillMaxWidth()) {
                items.forEach { (label, cents) ->
                    BudgetSummaryTile(label, cents, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun BudgetSummaryTile(
    label: String,
    cents: Long,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 9.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            "¥${formatMoney(cents)}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun BudgetHintCard(
    title: String,
    status: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.softCardShadow(MaterialTheme.shapes.medium),
        shape = MaterialTheme.shapes.medium,
        color = budgetCardColor(0.30f),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                status,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun budgetCardColor(emphasis: Float = 0.36f): Color = lerp(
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
    if (value <= 0.0 || !value.isFinite()) return ""
    return String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
}

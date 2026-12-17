package icu.freefeng.singleentry.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import icu.freefeng.singleentry.data.AppPreferences
import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.LedgerEntry
import icu.freefeng.singleentry.data.budgetForMonth
import icu.freefeng.singleentry.data.toBudgetCents
import icu.freefeng.singleentry.ui.GlassAlertDialog
import icu.freefeng.singleentry.ui.SettingsScaffold
import icu.freefeng.singleentry.ui.elasticVerticalOverscroll
import icu.freefeng.singleentry.ui.formatMoney
import icu.freefeng.singleentry.ui.glassDialogFieldColors
import icu.freefeng.singleentry.ui.ledgerPagePadding
import icu.freefeng.singleentry.ui.plus
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

internal enum class BudgetField(val title: String, val average: Boolean) {
    MonthlyExpense("支出预算", false),
    MonthlyIncome("收入预算", false),
    AverageExpense("平均支出预算", true),
    AverageIncome("平均收入预算", true)
}

private val BudgetInputPattern = Regex("""\d{0,8}(\.\d{0,2})?""")

@Composable
fun BudgetManagementScreen(
    entries: List<LedgerEntry>,
    preferences: AppPreferences,
    onBack: () -> Unit,
    onPreferencesChanged: (AppPreferences) -> Unit,
    bottomClearance: Dp = 24.dp
) {
    val currentMonth = remember { YearMonth.now() }
    var selectedMonthKey by rememberSaveable { mutableStateOf(currentMonth.toString()) }
    val month = remember(selectedMonthKey) { YearMonth.parse(selectedMonthKey) }
    val totals = remember(entries, month) { budgetTotals(entries, month) }
    val budget = preferences.budgetForMonth(month)
    val expense = budget.expenseBudget.toBudgetCents()
    val income = budget.incomeTarget.toBudgetCents()
    val hasExpenseOverride = preferences.monthlyBudgetByMonth[selectedMonthKey]?.isFinite() == true
    val hasIncomeOverride = preferences.monthlyIncomeTargetByMonth[selectedMonthKey]?.isFinite() == true
    val monthLabel = monthPrefix(month, currentMonth)
    var editing by rememberSaveable { mutableStateOf<BudgetField?>(null) }

    SettingsScaffold(
        topBar = {
            SettingsTopBar("每月预算", onBack) {
                if (month != currentMonth) {
                    TextButton(onClick = { selectedMonthKey = currentMonth.toString() }) { Text("回到本月") }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().elasticVerticalOverscroll(),
            contentPadding = ledgerPagePadding(bottom = bottomClearance) + padding,
            verticalArrangement = Arrangement.spacedBy(SettingsGroupGap)
        ) {
            item {
                BudgetOverview(totals, currentMonth) { selectedMonthKey = it.toString() }
            }
            item {
                SettingsCard {
                    PanelTitle("${monthLabel}预算")
                    BudgetRow(
                        Icons.Rounded.AccountBalanceWallet, "支出预算", expense, hasExpenseOverride,
                        expenseProgress(totals.expense, expense, hasExpenseOverride),
                        highlight = expense > 0 && totals.expense > expense
                    ) { editing = BudgetField.MonthlyExpense }
                    SettingsDivider()
                    BudgetRow(
                        Icons.Rounded.Savings, "收入预算", income, hasIncomeOverride,
                        incomeProgress(totals.income, income, hasIncomeOverride)
                    ) { editing = BudgetField.MonthlyIncome }
                }
            }
            item {
                SettingsCard {
                    PanelTitle("平均预算")
                    BudgetRow(Icons.Rounded.AccountBalanceWallet, "平均支出预算", preferences.monthlyBudget.toBudgetCents()) {
                        editing = BudgetField.AverageExpense
                    }
                    SettingsDivider()
                    BudgetRow(Icons.Rounded.Savings, "平均收入预算", preferences.monthlyIncomeTarget.toBudgetCents()) {
                        editing = BudgetField.AverageIncome
                    }
                }
            }
        }
    }

    editing?.let { field ->
        val amount = when (field) {
            BudgetField.MonthlyExpense -> budget.expenseBudget
            BudgetField.MonthlyIncome -> budget.incomeTarget
            BudgetField.AverageExpense -> preferences.monthlyBudget
            BudgetField.AverageIncome -> preferences.monthlyIncomeTarget
        }
        val overridden = when (field) {
            BudgetField.MonthlyExpense -> hasExpenseOverride
            BudgetField.MonthlyIncome -> hasIncomeOverride
            else -> false
        }
        BudgetEditor(
            title = if (field.average) field.title else monthLabel + field.title,
            amount = amount,
            average = field.average,
            overridden = overridden,
            onDismiss = { editing = null },
            onSave = { value ->
                onPreferencesChanged(preferences.withBudgetChange(month, field, value))
                editing = null
            }
        )
    }
}

internal data class BudgetTotals(val month: YearMonth, val expense: Long, val income: Long)

internal fun budgetTotals(
    entries: List<LedgerEntry>,
    month: YearMonth,
    zone: ZoneId = ZoneId.systemDefault()
): BudgetTotals {
    val start = month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val end = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
    var expense = 0L
    var income = 0L
    for (entry in entries) {
        if (entry.timestamp < start || entry.timestamp >= end) continue
        when (entry.type) {
            EntryType.EXPENSE -> expense += entry.amountCents
            EntryType.INCOME -> income += entry.amountCents
            else -> Unit
        }
    }
    return BudgetTotals(month, expense, income)
}

@Composable
private fun BudgetOverview(totals: BudgetTotals, current: YearMonth, onSelect: (YearMonth) -> Unit) {
    val month = totals.month
    val select by rememberUpdatedState(onSelect)
    SettingsCard(
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier
            .semantics {
                customActions = buildList {
                    add(CustomAccessibilityAction("上个月") { select(month.minusMonths(1)); true })
                    if (month < current) {
                        add(CustomAccessibilityAction("下个月") { select(month.plusMonths(1)); true })
                    }
                }
            }
            .pointerInput(month, current) {
                var drag = 0f
                detectHorizontalDragGestures(
                    onDragStart = { drag = 0f },
                    onDragEnd = {
                        if (drag > 48.dp.toPx()) select(month.minusMonths(1))
                        if (drag < -48.dp.toPx() && month < current) select(month.plusMonths(1))
                    },
                    onHorizontalDrag = { _, delta -> drag += delta }
                )
            }
    ) {
        AnimatedContent(
            targetState = totals,
            transitionSpec = {
                val direction = targetState.month.compareTo(initialState.month).coerceIn(-1, 1)
                (slideInHorizontally(tween(220)) { direction * it / 3 } + fadeIn(tween(180))) togetherWith
                    (slideOutHorizontally(tween(220)) { -direction * it / 3 } + fadeOut(tween(160)))
            },
            label = "budget_month_overview"
        ) { values ->
            BudgetSummaryRow(values, current)
        }
    }
}

internal fun BudgetTotals.summaryItems(current: YearMonth): List<Pair<String, String>> {
    val prefix = monthPrefix(month, current)
    return listOf(
        "${prefix}结余" to "¥${formatMoney(income - expense)}",
        "${prefix}支出" to "¥${formatMoney(-expense)}",
        "${prefix}收入" to "¥${formatMoney(income)}"
    )
}

@Composable
private fun BudgetSummaryRow(totals: BudgetTotals, current: YearMonth) {
    val items = totals.summaryItems(current)
    val measurer = rememberTextMeasurer()
    val gap = 6.dp
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp)) {
        val gapPixels = with(LocalDensity.current) { gap.roundToPx() }
        val cellWidth = ((constraints.maxWidth - gapPixels * 2) / 3).coerceAtLeast(1)
        // Fit all three values together so the columns keep a shared baseline on narrow screens.
        fun fitted(style: TextStyle, text: (Pair<String, String>) -> String): TextStyle {
            val widest = items.maxOf { measurer.measure(text(it), style, softWrap = false).size.width }
            if (widest <= cellWidth) return style
            return style.copy(fontSize = style.fontSize * (cellWidth.toFloat() / widest * 0.97f))
        }
        val labelStyle = fitted(MaterialTheme.typography.labelSmall) { it.first }
        val amountStyle = fitted(MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)) { it.second }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            items.forEach { (label, amount) ->
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        label, style = labelStyle, maxLines = 1,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.72f)
                    )
                    Text(amount, style = amountStyle, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun PanelTitle(title: String) {
    Text(
        title,
        modifier = Modifier.padding(start = 18.dp, top = 16.dp, end = 18.dp, bottom = 3.dp),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun BudgetRow(
    icon: ImageVector,
    label: String,
    amount: Long,
    overridden: Boolean = false,
    progress: String = "",
    highlight: Boolean = false,
    onClick: () -> Unit
) {
    val value = if (amount == 0L && !overridden) "未设置" else "¥${formatMoney(amount)}"
    val titleStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
    val valueStyle = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium)
    val measurer = rememberTextMeasurer()
    Row(
        Modifier.fillMaxWidth().clickable(onClickLabel = "编辑$label", onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconTile { SettingsIcon(icon) }
        BoxWithConstraints(Modifier.weight(1f).padding(start = 11.dp, end = 5.dp)) {
            val amountWidth = measurer.measure(value, valueStyle, softWrap = false).size.width
            val titleWidth = measurer.measure(label, titleStyle, softWrap = false).size.width
            val gap = 8.dp
            val stacked = titleWidth + amountWidth + with(LocalDensity.current) { gap.roundToPx() } > constraints.maxWidth
            val amountColor = if (amount == 0L && !overridden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(label, style = titleStyle)
                    if (stacked) Text(value, style = valueStyle, color = amountColor)
                    if (progress.isNotBlank()) {
                        Text(
                            progress, style = MaterialTheme.typography.bodySmall,
                            color = if (highlight) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (!stacked) Text(value, style = valueStyle, color = amountColor, textAlign = TextAlign.End)
            }
        }
        SettingsChevron()
    }
}

internal fun expenseProgress(actual: Long, limit: Long, overridden: Boolean): String = when {
    limit == 0L && overridden -> "已设为 ¥0.00"
    limit <= 0L -> "可设置每月支出上限"
    actual > limit -> "已超支 ¥${formatMoney(actual - limit)}"
    actual == limit -> "预算已用完"
    actual >= limit - limit / 5 -> "已用 ${(actual * 100 / limit).coerceAtMost(99)}% · 剩余 ¥${formatMoney(limit - actual)}"
    else -> "剩余 ¥${formatMoney(limit - actual)}"
}

internal fun incomeProgress(actual: Long, target: Long, overridden: Boolean): String = when {
    target == 0L && overridden -> "已设为 ¥0.00"
    target <= 0L -> "可设置每月收入目标"
    actual >= target -> "收入目标已达成"
    else -> "还差 ¥${formatMoney(target - actual)}"
}

@Composable
private fun BudgetEditor(
    title: String,
    amount: Double,
    average: Boolean,
    overridden: Boolean,
    onDismiss: () -> Unit,
    onSave: (Double?) -> Unit
) {
    val initial = amount.takeIf { it > 0.0 || overridden }?.let(::formatBudgetInput).orEmpty()
    var draft by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(initial, selection = TextRange(0, initial.length)))
    }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var reset by rememberSaveable { mutableStateOf(false) }
    val changed = changedBudgetAmount(draft.text, amount, average || overridden)
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        scrollText = true,
        text = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draft,
                    enabled = !reset,
                    onValueChange = { if (BudgetInputPattern.matches(it.text)) draft = it },
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    label = { Text("金额") },
                    prefix = { Text("¥ ") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    colors = glassDialogFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { keyboard?.hide() })
                )
                if (overridden) {
                    Row(
                        Modifier.fillMaxWidth().toggleable(reset, role = Role.Checkbox) { reset = it },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = reset, onCheckedChange = null, modifier = Modifier.padding(12.dp))
                        Text("恢复使用平均预算", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            LaunchedEffect(Unit) { if (!reset) focus.requestFocus() }
        },
        confirmButton = {
            TextButton(enabled = reset || changed != null, onClick = { onSave(if (reset) null else changed) }) {
                Text("保存")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

// Null removes just this month's override. A saved 0 remains a real override.
internal fun AppPreferences.withBudgetChange(month: YearMonth, field: BudgetField, amount: Double?): AppPreferences {
    val key = month.toString()
    fun Map<String, Double>.updated() = if (amount == null) this - key else this + (key to amount)
    return when (field) {
        BudgetField.MonthlyExpense -> copy(monthlyBudgetByMonth = monthlyBudgetByMonth.updated())
        BudgetField.MonthlyIncome -> copy(monthlyIncomeTargetByMonth = monthlyIncomeTargetByMonth.updated())
        BudgetField.AverageExpense -> copy(monthlyBudget = requireNotNull(amount))
        BudgetField.AverageIncome -> copy(monthlyIncomeTarget = requireNotNull(amount))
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

private fun monthPrefix(month: YearMonth, currentMonth: YearMonth): String = when {
    month == currentMonth -> "本月"
    month.year == currentMonth.year -> "${month.monthValue}月"
    else -> "${month.year}年${month.monthValue}月"
}

private fun formatBudgetInput(value: Double): String {
    if (value < 0.0 || !value.isFinite()) return ""
    return String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
}

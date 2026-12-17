package icu.freefeng.singleentry.ui.screens

import icu.freefeng.singleentry.data.AppPreferences
import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.LedgerEntry
import icu.freefeng.singleentry.data.MonthlyBudgetValues
import icu.freefeng.singleentry.data.budgetForMonth
import icu.freefeng.singleentry.ui.formatMoney
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class BudgetManagementTest {
    private val month = YearMonth.of(2026, 12)

    @Test fun summaryUsesSignedExpenseAndReturnsTheThreeMonthlyTotalsInOrder() {
        val totals = BudgetTotals(month, expense = 339653L, income = 0L)
        val items = totals.summaryItems(month)
        assertEquals(listOf("本月结余", "本月支出", "本月收入"), items.map { it.first })
        assertEquals(listOf(-339653L, -339653L, 0L).map { "¥${formatMoney(it)}" }, items.map { it.second })
        val surplus = totals.copy(income = 400000L).summaryItems(month)
        assertEquals("¥${formatMoney(60347L)}", surplus.first().second)
    }

    @Test fun historicalSummaryUsesTheSelectedMonthAndIncludesYearAcrossJanuary() {
        val empty = BudgetTotals(month.minusMonths(1), 0L, 0L)
        assertEquals(listOf("11月结余", "11月支出", "11月收入"), empty.summaryItems(month).map { it.first })
        val previousYear = empty.summaryItems(YearMonth.of(2027, 1))
        assertEquals("2026年11月结余", previousYear.first().first)
        assertEquals("¥${formatMoney(0L)}", previousYear[1].second)
    }

    @Test fun summaryRespectsLocalMonthBoundariesAndCountsEachPurchaseOnce() {
        val zone = ZoneId.of("Asia/Shanghai")
        val start = month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val next = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val expense = LedgerEntry(title = "苹果和鸡蛋", amountCents = 2999L, timestamp = start,
            multiLevelCategories = listOf("multi:fresh:苹果", "multi:fresh:鸡蛋"))
        val entries = listOf(
            expense.copy(timestamp = start - 1), expense, expense.copy(type = EntryType.NOTE),
            expense.copy(type = EntryType.INCOME, amountCents = 8099L, timestamp = next - 1),
            expense.copy(timestamp = next)
        )
        assertEquals(BudgetTotals(month, 2999L, 8099L), budgetTotals(entries, month, zone))
    }

    @Test fun resetOnlyRemovesTheChosenMonthsOverrideAndZeroStillOverrides() {
        val other = month.plusMonths(1)
        val original = AppPreferences()
            .withBudgetChange(month, BudgetField.MonthlyExpense, 0.0)
            .withBudgetChange(month, BudgetField.MonthlyIncome, 999.99)
            .withBudgetChange(other, BudgetField.MonthlyExpense, 888.88)
            .withBudgetChange(month, BudgetField.AverageExpense, 500.29)
            .withBudgetChange(month, BudgetField.AverageIncome, 1000.25)
        assertEquals(MonthlyBudgetValues(0.0, 999.99), original.budgetForMonth(month))
        val reset = original.withBudgetChange(month, BudgetField.MonthlyExpense, null)
        assertFalse(month.toString() in reset.monthlyBudgetByMonth)
        assertEquals(MonthlyBudgetValues(500.29, 999.99), reset.budgetForMonth(month))
        assertEquals(MonthlyBudgetValues(888.88, 1000.25), reset.budgetForMonth(other))
        assertEquals(MonthlyBudgetValues(500.29, 1000.25),
            reset.withBudgetChange(month, BudgetField.MonthlyIncome, null).budgetForMonth(month))
    }

    @Test fun progressDistinguishesAbsentZeroAtLimitOverAndMet() {
        assertEquals("可设置每月支出上限", expenseProgress(0, 0, false))
        assertEquals("已设为 ¥0.00", expenseProgress(0, 0, true))
        assertEquals("预算已用完", expenseProgress(300000, 300000, true))
        assertEquals("已超支 ¥${formatMoney(39653)}", expenseProgress(339653, 300000, true))
        assertEquals("已用 80% · 剩余 ¥${formatMoney(2000)}", expenseProgress(8000, 10000, true))
        assertEquals("还差 ¥${formatMoney(1)}", incomeProgress(2999, 3000, false))
        assertEquals("收入目标已达成", incomeProgress(3000, 3000, false))
    }
}

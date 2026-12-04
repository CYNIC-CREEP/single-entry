package icu.freefeng.singleentry.data

import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class MonthlyBudgetTest {
    @Test
    fun `month uses its explicit expense and income values`() {
        val preferences = AppPreferences(
            monthlyBudget = 3000.0,
            monthlyIncomeTarget = 1000.0,
            monthlyBudgetByMonth = mapOf("2026-06" to 2400.0),
            monthlyIncomeTargetByMonth = mapOf("2026-06" to 1800.0)
        )

        val result = preferences.budgetForMonth(YearMonth.of(2026, 6))

        assertEquals(2400.0, result.expenseBudget, 0.0)
        assertEquals(1800.0, result.incomeTarget, 0.0)
    }

    @Test
    fun `unset month uses average values instead of another month override`() {
        val preferences = AppPreferences(
            monthlyBudget = 3000.0,
            monthlyIncomeTarget = 1000.0,
            monthlyBudgetByMonth = mapOf(
                "2026-03" to 2200.0,
                "2026-05" to 2600.0,
                "2026-08" to 9999.0
            ),
            monthlyIncomeTargetByMonth = mapOf("2026-05" to 1700.0)
        )

        val result = preferences.budgetForMonth(YearMonth.of(2026, 7))

        assertEquals(3000.0, result.expenseBudget, 0.0)
        assertEquals(1000.0, result.incomeTarget, 0.0)
    }

    @Test
    fun `explicit zero month values still override changed averages`() {
        val preferences = AppPreferences(
            monthlyBudgetByMonth = mapOf("2026-06" to 0.0),
            monthlyIncomeTargetByMonth = mapOf("2026-06" to 0.0),
        ).copy(monthlyBudget = 3200.0, monthlyIncomeTarget = 1200.0)

        val june = preferences.budgetForMonth(YearMonth.of(2026, 6))
        val july = preferences.budgetForMonth(YearMonth.of(2026, 7))

        assertEquals(MonthlyBudgetValues(0.0, 0.0), june)
        assertEquals(MonthlyBudgetValues(3200.0, 1200.0), july)
    }

    @Test
    fun `month before first configured value uses average values`() {
        val preferences = AppPreferences(
            monthlyBudget = 3000.0,
            monthlyIncomeTarget = 800.0,
            monthlyBudgetByMonth = mapOf("2026-05" to 2600.0),
            monthlyIncomeTargetByMonth = mapOf("2026-05" to 1700.0)
        )

        val result = preferences.budgetForMonth(YearMonth.of(2026, 2))

        assertEquals(3000.0, result.expenseBudget, 0.0)
        assertEquals(800.0, result.incomeTarget, 0.0)
    }

    @Test
    fun `annual expense budget sums average values and isolated overrides`() {
        val preferences = AppPreferences(
            monthlyBudget = 1000.0,
            monthlyBudgetByMonth = mapOf(
                "2026-01" to 2000.0,
                "2026-07" to 3000.0
            )
        )

        assertEquals(15_000.0, preferences.expenseBudgetForYear(2026), 0.0)
    }

    @Test
    fun `changing average only changes months without overrides`() {
        val original = AppPreferences(
            monthlyBudget = 3000.0,
            monthlyIncomeTarget = 1000.0,
            monthlyBudgetByMonth = mapOf("2026-06" to 2400.0),
            monthlyIncomeTargetByMonth = mapOf("2026-06" to 1800.0)
        )
        val changed = original.copy(
            monthlyBudget = 3600.0,
            monthlyIncomeTarget = 1200.0
        )

        val june = changed.budgetForMonth(YearMonth.of(2026, 6))
        val july = changed.budgetForMonth(YearMonth.of(2026, 7))

        assertEquals(2400.0, june.expenseBudget, 0.0)
        assertEquals(1800.0, june.incomeTarget, 0.0)
        assertEquals(3600.0, july.expenseBudget, 0.0)
        assertEquals(1200.0, july.incomeTarget, 0.0)
    }
}

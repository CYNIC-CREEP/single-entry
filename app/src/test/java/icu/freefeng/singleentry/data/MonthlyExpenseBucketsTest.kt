package icu.freefeng.singleentry.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MonthlyExpenseBucketsTest {
    @Test fun mealsAndDrinksAreDining() {
        assertTrue(entry("multi-group:meals").isMultiLevelDiningExpense())
        assertTrue(entry("multi:drinks:果茶").isMultiLevelDiningExpense())
        assertFalse(entry("multi:groceries:方便面").isMultiLevelDiningExpense())
    }

    @Test fun requestedGroupsAreShoppingButRecurringDigitalLeavesAreNot() {
        assertTrue(entry("multi-group:groceries").isMultiLevelShoppingExpense())
        assertTrue(entry("multi:fresh:苹果").isMultiLevelShoppingExpense())
        assertTrue(entry("multi:digital:耳机").isMultiLevelShoppingExpense())
        assertFalse(entry("multi:digital:话费").isMultiLevelShoppingExpense())
        assertFalse(entry("multi:digital:流量").isMultiLevelShoppingExpense())
        assertFalse(entry("multi:digital:车充").isMultiLevelShoppingExpense())
    }

    private fun entry(category: String) = LedgerEntry(title = "测试", amountCents = 100, category = category)
}

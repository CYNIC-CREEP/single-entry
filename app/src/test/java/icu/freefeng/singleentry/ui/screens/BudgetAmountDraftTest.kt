package icu.freefeng.singleentry.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BudgetAmountDraftTest {
    @Test
    fun saveIsAvailableOnlyForAChangeToTheDisplayedAmount() {
        assertNull(changedBudgetAmount(null, 3000.0))
        assertNull(changedBudgetAmount("3000.00", 3000.0))
        assertEquals(3142.50, changedBudgetAmount("3142.50", 3000.0))
        assertEquals(0.0, changedBudgetAmount("", 3000.0))
        assertNull(changedBudgetAmount("0.00", 0.0))
        assertNull(changedBudgetAmount("12.35", 12.349))
    }

    @Test
    fun explicitZeroCanOverrideAnInheritedZero() {
        assertEquals(0.0, changedBudgetAmount("0", 0.0, zeroIsConfigured = false))
        assertEquals(0.0, changedBudgetAmount("0.00", 0.0, zeroIsConfigured = false))
        assertEquals(0.0, changedBudgetAmount("0", 3000.0, zeroIsConfigured = false))
        assertNull(changedBudgetAmount(null, 0.0, zeroIsConfigured = false))
        assertNull(changedBudgetAmount("", 0.0, zeroIsConfigured = false))
        assertNull(changedBudgetAmount("0", 0.0, zeroIsConfigured = true))
    }

    @Test
    fun incompleteAndOutOfRangeInputCannotBeSaved() {
        assertNull(changedBudgetAmount(".", 3000.0))
        assertNull(changedBudgetAmount("-1", 3000.0))
        assertNull(changedBudgetAmount("123456789", 3000.0))
        assertNull(changedBudgetAmount("12.999", 3000.0))
        assertNull(changedBudgetAmount("Infinity", 3000.0))
    }
}

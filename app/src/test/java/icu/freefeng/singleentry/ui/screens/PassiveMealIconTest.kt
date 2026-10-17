package icu.freefeng.singleentry.ui.screens

import icu.freefeng.singleentry.data.*
import org.junit.Assert.*
import org.junit.Test

class PassiveMealIconTest {
    @Test fun entryMarkersArePassiveAndPickerKeysRemainUnchanged() {
        assertEquals("passive-meal:早", cuteMarkerKey(LedgerEntry(title = "早餐", amountCents = 100)))
        assertEquals("passive-meal:canteen", cuteMarkerKey(LedgerEntry(title = "食堂", amountCents = 100)))
        assertEquals("expense:meal", expenseCuteMarkerKey("meal"))
        assertEquals("expense:meal", cuteMarkerKey(LedgerEntry(title = "早餐包子", amountCents = 100, category = "meal")))
        assertEquals("income:salary", cuteMarkerKey(LedgerEntry(title = "早餐", amountCents = 100, type = EntryType.INCOME, incomeSource = "salary")))
    }

    @Test fun coldDishHasADistinctDrawableInsteadOfTheRiceFallback() {
        val item = allMultiExpenseItems.first { it.id == "multi:meals:凉菜" }
        assertEquals("cold_dish", multiLeafIconKindFor(item))
        assertNotEquals(multiLeafIconKindFor(MultiExpenseItem("meals", "盖浇饭")), multiLeafIconKindFor(item))
    }
}

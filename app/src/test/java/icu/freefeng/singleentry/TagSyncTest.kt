package icu.freefeng.singleentry

import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.LedgerEntry
import org.junit.Assert.assertEquals
import org.junit.Test

class TagSyncTest {
    @Test
    fun `multi-level sync copies primary and complete leaf list`() {
        val target = LedgerEntry(
            id = 2,
            title = "同一家店",
            amountCents = 1200,
            type = EntryType.EXPENSE,
            category = "multi-group:meals",
            singleLevelCategory = "meal",
            multiLevelCategory = "multi-group:meals",
            multiLevelCategories = listOf("multi-group:meals")
        )

        val updates = buildExpenseTagSyncUpdates(
            sourceEntries = listOf(target),
            multiTagSelectionEnabled = true,
            isManual = { false },
            multiRule = { listOf("multi:meals:炒饭", "multi:meals:拌面") }
        )

        assertEquals(1, updates.size)
        assertEquals("multi:meals:炒饭", updates.single().category)
        assertEquals("multi:meals:炒饭", updates.single().multiLevelCategory)
        assertEquals(listOf("multi:meals:炒饭", "multi:meals:拌面"), updates.single().multiLevelCategories)
        assertEquals("meal", updates.single().singleLevelCategory)
    }

    @Test
    fun `sync normalizes a legacy target while retaining its original category`() {
        val target = LedgerEntry(
            id = 3,
            title = "重复账目",
            amountCents = 900,
            category = "other",
            multiLevelCategory = "multi-group:groceries",
            multiLevelCategories = listOf("multi-group:groceries")
        )

        val updated = buildExpenseTagSyncUpdates(
            sourceEntries = listOf(target),
            multiTagSelectionEnabled = false,
            isManual = { false },
            multiRule = { listOf("multi:groceries:牛奶", "multi:groceries:大米") }
        ).single()

        assertEquals("multi:groceries:牛奶", updated.category)
        assertEquals("other", updated.singleLevelCategory)
        assertEquals("multi:groceries:牛奶", updated.multiLevelCategory)
        assertEquals(listOf("multi:groceries:牛奶"), updated.multiLevelCategories)
    }

    @Test
    fun `manual targets are never overwritten`() {
        val target = LedgerEntry(id = 4, title = "手动账目", amountCents = 500, category = "meal")
        val updates = buildExpenseTagSyncUpdates(
            sourceEntries = listOf(target),
            multiTagSelectionEnabled = false,
            isManual = { true },
            multiRule = { listOf("multi-group:drinks") }
        )
        assertEquals(emptyList<LedgerEntry>(), updates)
    }
}

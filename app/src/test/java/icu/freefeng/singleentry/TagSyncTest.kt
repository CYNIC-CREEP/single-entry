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
            multiLevelEnabled = true,
            multiTagSelectionEnabled = true,
            isManual = { false },
            singleRule = { null },
            multiRule = { listOf("multi:meals:炒饭", "multi:meals:拌面") }
        )

        assertEquals(1, updates.size)
        assertEquals("multi:meals:炒饭", updates.single().category)
        assertEquals("multi:meals:炒饭", updates.single().multiLevelCategory)
        assertEquals(listOf("multi:meals:炒饭", "multi:meals:拌面"), updates.single().multiLevelCategories)
        assertEquals("meal", updates.single().singleLevelCategory)
    }

    @Test
    fun `single-level sync preserves stored multi-level choice`() {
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
            multiLevelEnabled = false,
            multiTagSelectionEnabled = false,
            isManual = { false },
            singleRule = { "shopping" },
            multiRule = { emptyList() }
        ).single()

        assertEquals("shopping", updated.category)
        assertEquals("shopping", updated.singleLevelCategory)
        assertEquals("multi-group:groceries", updated.multiLevelCategory)
        assertEquals(listOf("multi-group:groceries"), updated.multiLevelCategories)
    }

    @Test
    fun `manual targets are never overwritten`() {
        val target = LedgerEntry(id = 4, title = "手动账目", amountCents = 500, category = "meal")
        val updates = buildExpenseTagSyncUpdates(
            sourceEntries = listOf(target),
            multiLevelEnabled = false,
            multiTagSelectionEnabled = false,
            isManual = { true },
            singleRule = { "drink" },
            multiRule = { emptyList() }
        )
        assertEquals(emptyList<LedgerEntry>(), updates)
    }
}

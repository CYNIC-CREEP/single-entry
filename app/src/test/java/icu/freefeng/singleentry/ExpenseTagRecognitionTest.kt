package icu.freefeng.singleentry

import icu.freefeng.singleentry.data.AppPreferences
import icu.freefeng.singleentry.data.BillImportManager
import icu.freefeng.singleentry.data.ClipboardExpenseParser
import icu.freefeng.singleentry.data.DataTransferManager
import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.LedgerEntry
import icu.freefeng.singleentry.data.withExpenseTags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpenseTagRecognitionTest {
    private val groceryLabels = listOf("multi:fresh:鸡蛋", "multi:fresh:土豆", "multi:fresh:番茄")
    private val groceries = LedgerEntry(title = "鸡蛋，土豆，番茄", amountCents = 2800)

    @Test
    fun defaultAndRestoredMultiTagSettingsArePreserved() {
        assertTrue(AppPreferences().multiTagSelectionEnabled)
        val backup = """{"formatVersion":1,"places":[],"entries":[],"preferences":{}}"""
        assertTrue(DataTransferManager.decodeBackup(backup).preferences.multiTagSelectionEnabled)
        assertFalse(DataTransferManager.decodeBackup(backup.replace("{}", """{"multiTagSelectionEnabled":false}"""))
            .preferences.multiTagSelectionEnabled)
    }

    @Test
    fun clipboardAndImportedGroceriesRemainOneExpenseWithAllTheNamedProducts() {
        val input = "鸡蛋，土豆，番茄28元"
        val clip = ClipboardExpenseParser.parseAll(input).single()
        assertEquals(groceries.title, clip.title)
        assertEquals(groceries.amountCents, clip.amountCents)
        assertEquals(groceryLabels, recognizedExpenseTags(groceries, true))
        assertEquals(groceryLabels, recognizedExpenseTags(groceries, true, listOf("multi-group:fresh")))
        val imported = BillImportManager.parseText(input).entries.single()
        assertEquals(groceryLabels, imported.multiLevelCategories)
        assertEquals(2800L, imported.amountCents)
        val single = BillImportManager.parseText(input, allowMultiple = false).entries.single()
        assertEquals(listOf(single.category), single.multiLevelCategories)
        assertTrue(single.category in groceryLabels)
    }

    @Test
    fun aSavedSingleChoiceIsStableOnTheNextScanAndCanExpandBackToAllLeaves() {
        val single = recognizedExpenseTags(groceries, false)
        assertTrue(single.single() in groceryLabels)
        val saved = groceries.copy(id = 9).withExpenseTags(single)
        assertEquals(single, recognizedExpenseTags(saved, false))
        assertEquals(groceryLabels.toSet(), recognizedExpenseTags(saved, true).toSet())
        assertEquals(single.single(), recognizedExpenseTags(saved, true).first())
    }

    @Test
    fun scanSkipsManualIgnoredAndNonExpensesAndKeepsAmountsAndIdentity() {
        val old = groceries.copy(id = 1, category = "multi-group:fresh", placeId = 4, timestamp = 1234)
        val history = listOf(old, old.copy(id = 2), old.copy(id = 3), old.copy(id = 4, type = EntryType.INCOME),
            old.copy(id = 5, type = EntryType.NOTE), old.copy(id = 6, title = "未标具体商品", category = "multi:meals:炒饭",
                multiLevelCategories = listOf("multi:meals:炒饭")))
        fun scan(rows: List<LedgerEntry>) = buildRecognizedExpenseUpdates(
            rows, true, isManual = { it.id == 2L }, isDismissed = { item, _ -> item.id == 3L },
            rules = { emptyList() }
        )
        val updated = scan(history).single()
        assertEquals(old.withExpenseTags(groceryLabels), updated)
        assertTrue(scan(listOf(updated)).isEmpty())
    }

    @Test
    fun recognizingOldMedicationEntriesOnlyRefinesUnprotectedEyeDrops() {
        val medication = listOf("multi:health:药物")
        val eyeDrops = listOf("multi:health:眼药水")
        val old = LedgerEntry(id = 1, title = "滴眼液", amountCents = 2300).withExpenseTags(medication)
        val updated = buildRecognizedExpenseUpdates(
            listOf(old, old.copy(id = 2), old.copy(id = 3, title = "感冒药")),
            allowMultiple = true,
            isManual = { it.id == 2L },
            isDismissed = { _, _ -> false },
            rules = { medication }
        )
        assertEquals(listOf(old.withExpenseTags(eyeDrops)), updated)
    }

    @Test
    fun itemSpecificRulesDoNotSuppressAnIndependentIngredient() {
        val labels = recognizedExpenseTags(groceries.copy(title = "鸡蛋面、鸡蛋、土豆、土豆"), true)
        assertEquals(listOf("multi:meals:汤面", "multi:fresh:鸡蛋", "multi:fresh:土豆"), labels)
    }
}

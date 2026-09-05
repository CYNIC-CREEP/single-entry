package icu.freefeng.singleentry.ui.screens

import icu.freefeng.singleentry.data.LedgerEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MergedLedgerDisplayItemsTest {
    @Test
    fun homogeneousSecondaryTagsKeepTheirLeafIdentity() {
        val items = buildMergedLedgerDisplayItems(
            entries = listOf(
                expense(1, "早高峰地铁", "multi:travel:地铁", 300),
                expense(2, "晚高峰地铁", "multi:travel:地铁", 400),
            ),
            enabled = true,
        )

        assertEquals(1, items.size)
        assertTrue(items.single() is MergedLedgerDisplayItem.Group)
        val summary = (items.single() as MergedLedgerDisplayItem.Group).value.summaryEntry
        assertEquals("地铁", summary.title)
        assertEquals("multi:travel:地铁", summary.category)
        assertEquals(listOf("multi:travel:地铁"), summary.multiLevelCategories)
        assertEquals(700L, summary.amountCents)
    }

    @Test
    fun mixedSecondaryTagsFallBackToTheirFirstLevelGroup() {
        val items = buildMergedLedgerDisplayItems(
            entries = listOf(
                expense(1, "地铁", "multi:travel:地铁", 300),
                expense(2, "公交", "multi:travel:公交", 200),
            ),
            enabled = true,
        )

        assertEquals(1, items.size)
        val summary = (items.single() as MergedLedgerDisplayItem.Group).value.summaryEntry
        assertEquals("出行旅游", summary.title)
        assertEquals("multi-group:travel", summary.category)
        assertEquals(listOf("multi-group:travel"), summary.multiLevelCategories)
    }

    @Test
    fun sameDrinkMerchantUsesMerchantNameEvenWhenLeafTagsDiffer() {
        val items = buildMergedLedgerDisplayItems(
            entries = listOf(
                expense(1, "茶百道（青提茉莉）", "multi:drinks:果茶", 1_349, "茶百道"),
                expense(2, "茶百道（杨枝甘露）", "multi:drinks:奶茶", 1_447, "茶百道"),
            ),
            enabled = true,
        )

        assertEquals(1, items.size)
        val group = (items.single() as MergedLedgerDisplayItem.Group).value
        assertEquals("茶百道", group.label)
        assertTrue(group.key.startsWith("merchant:drinks:"))
        assertEquals("茶百道", group.summaryEntry.title)
        assertEquals("multi-group:drinks", group.summaryEntry.category)
        assertEquals(2_796L, group.summaryEntry.amountCents)
    }

    @Test
    fun sameMerchantAlsoMergesEntriesAlreadyMarkedWithFirstLevelCategory() {
        val items = buildMergedLedgerDisplayItems(
            entries = listOf(
                expense(1, "霸王茶姬 轻沫观音", "multi-group:drinks", 1_800, "霸王茶姬"),
                expense(2, "霸王茶姬 千峰翠", "multi-group:drinks", 1_800, "霸王茶姬"),
            ),
            enabled = true,
        )

        val group = (items.single() as MergedLedgerDisplayItem.Group).value
        assertEquals("霸王茶姬", group.summaryEntry.title)
        assertEquals("multi-group:drinks", group.summaryEntry.category)
    }

    @Test
    fun excludedEntryStaysStandaloneAndDissolvesTheRemainingSingleEntryGroup() {
        val first = expense(1, "早高峰地铁", "multi:travel:地铁", 300)
        val second = expense(2, "晚高峰地铁", "multi:travel:地铁", 400)

        val items = buildMergedLedgerDisplayItems(
            entries = listOf(first, second),
            enabled = true,
            excludedEntryIds = setOf(first.id),
        )

        assertEquals(2, items.size)
        assertTrue(items.all { it is MergedLedgerDisplayItem.Entry })
        assertEquals(listOf(first.id, second.id), items.map { (it as MergedLedgerDisplayItem.Entry).value.id })
    }

    private fun expense(
        id: Long,
        title: String,
        category: String,
        amountCents: Long,
        placeName: String? = null,
    ) = LedgerEntry(
        id = id,
        title = title,
        amountCents = amountCents,
        category = category,
        placeName = placeName,
        multiLevelCategory = category,
        multiLevelCategories = listOf(category),
        timestamp = id,
    )
}

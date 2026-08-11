package icu.freefeng.singleentry.ui.screens

import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.LedgerEntry
import org.junit.Assert.assertEquals
import org.junit.Test

class LedgerSearchTest {
    private val entries = listOf(
        LedgerEntry(
            id = 1,
            title = "绿茶餐厅",
            amountCents = 8_800,
            category = "multi:meals:家常餐",
            placeName = "绿茶餐厅",
            note = "朋友聚餐",
            timestamp = 1_800_000_000_000
        ),
        LedgerEntry(
            id = 2,
            title = "杭州到上海高铁",
            amountCents = 12_300,
            category = "multi:travel:高铁",
            routeOrigin = "杭州",
            routeDestination = "上海",
            timestamp = 1_700_000_000_000
        ),
        LedgerEntry(
            id = 3,
            title = "工资",
            amountCents = 500_000,
            type = EntryType.INCOME,
            incomeSource = "salary",
            timestamp = 1_600_000_000_000
        )
    )

    @Test
    fun searchesTitlePlaceAndNote() {
        assertEquals(listOf(1L), searchLedgerEntries(entries, "绿茶").map { it.id })
        assertEquals(listOf(1L), searchLedgerEntries(entries, "朋友 聚餐").map { it.id })
    }

    @Test
    fun searchesMarkerAndRouteAndKeepsNewestFirst() {
        assertEquals(listOf(2L), searchLedgerEntries(entries, "高铁").map { it.id })
        assertEquals(listOf(2L), searchLedgerEntries(entries, "杭州 上海").map { it.id })
        assertEquals(listOf(3L), searchLedgerEntries(entries, "工资").map { it.id })
    }

    @Test
    fun blankOrUnknownQueriesReturnNothing() {
        assertEquals(emptyList<Long>(), searchLedgerEntries(entries, "   ").map { it.id })
        assertEquals(emptyList<Long>(), searchLedgerEntries(entries, "不存在").map { it.id })
    }
}

package icu.freefeng.singleentry.data

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class PdfBlueCoverTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val start = LocalDate.of(2026, 11, 30)
    private val meal = LedgerEntry(title = "午餐", amountCents = 1018L,
        timestamp = start.atTime(12, 0).atZone(zone).toInstant().toEpochMilli(),
        category = "multi:meals:炒饭", multiLevelCategories = listOf("multi:meals:炒饭", "multi:drinks:咖啡"))
    private val dinner = meal.copy(title = "晚餐", amountCents = 1119L)
    private val salary = meal.copy(title = "工资", amountCents = 300000L, type = EntryType.INCOME,
        incomeSource = "salary", timestamp = meal.timestamp + 86400000L)
    private val note = meal.copy(title = "日记", type = EntryType.NOTE, amountCents = 0L)
    private fun snapshot(vararg rows: LedgerEntry) = billExportSnapshot(
        rows.toList(), BillExportRange(start, start.plusDays(4)), start.plusDays(1), zone
    )

    @Test fun evenMedianAndDailyAmountsRoundHalfCentsUsingOnlyThePrimaryFlow() {
        val report = pdfBlueStats(snapshot(meal, dinner, salary, note))
        assertFalse(report.income)
        assertEquals(2137L, report.total)
        assertEquals(2, report.count)
        assertEquals(1069L, report.median)
        assertEquals(1069L, report.daily)
        assertEquals(1119L, report.maximum)
        assertEquals(PdfBlueDay(start, 2137, 2, 1119), report.days.single())
        assertEquals(listOf("正餐主食" to 2137L), report.groups)
        assertTrue(report.shops.isEmpty())
    }

    @Test fun onlyRecordedShopsAreComparedAndDisabledFieldsDoNotReappearInStatistics() {
        val rows = snapshot(meal.copy(placeName = "午间小馆"), dinner.copy(placeName = "午间小馆"),
            meal.copy(title = "某连锁店", amountCents = 21900L, note = "备注商户"))
        val report = pdfBlueStats(rows)
        assertEquals(BillShop("午间小馆", 2137L, 2, 1), report.shops.single())
        assertEquals(1119L, report.median)
        val hidden = pdfBlueStats(rows.copy(options = BillExportOptions(includeTags = false, includePlaces = false)))
        assertTrue(hidden.shops.isEmpty())
        assertEquals(listOf("100 至不足 500 元" to 21900L, "10 至不足 20 元" to 2137L), hidden.groups)
        assertEquals(report.total, hidden.groups.sumOf { it.second })
    }

    @Test fun incomeOnlyUsesTheCorrectDateAndSourceAndNotesNeverChangeTotals() {
        val report = pdfBlueStats(snapshot(salary, note))
        assertTrue(report.income)
        assertEquals(300000L, report.total)
        assertEquals(150000L, report.daily)
        assertEquals(300000L, report.median)
        assertEquals(start.plusDays(1), report.days.single().date)
        assertEquals(listOf("工资" to 300000L), report.groups)
        val empty = pdfBlueStats(snapshot(note))
        assertTrue(empty.days.isEmpty() && empty.groups.isEmpty() && empty.shops.isEmpty())
        assertEquals(0L, empty.median)
    }
}

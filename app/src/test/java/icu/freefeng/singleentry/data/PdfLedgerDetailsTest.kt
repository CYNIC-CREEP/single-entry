package icu.freefeng.singleentry.data

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class PdfLedgerDetailsTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val first = LocalDate.of(2026, 12, 28)
    private fun bill(offset: Int, cents: Long = 750L) = LedgerEntry(
        title = "午饭", amountCents = cents, category = "multi:meals:炒饭",
        timestamp = first.plusDays(offset.toLong()).atTime(11, 5).atZone(zone).toInstant().toEpochMilli()
    )
    private fun snapshot(rows: List<LedgerEntry>) = billExportSnapshot(
        rows, BillExportRange(first, first.plusDays(15)), first.plusDays(15), zone
    )
    private fun pages(report: BillExportSnapshot, width: Int = 90) =
        pdfLedgerPages(report) { text, _ -> pdfWrap(text) { _, _ -> width } }

    @Test fun orangeAndBlueKeepNormalDaysTogetherAndUseTheirOwnPageRhythm() {
        val counts = listOf(4, 8, 3, 6, 5, 2, 8, 2, 9)
        val report = snapshot(counts.flatMapIndexed { day, count -> List(count) { bill(day) } })
        val orange = pages(report.copy(pdfStyle = PdfStyle.CITRUS))
        val blue = pages(report.copy(pdfStyle = PdfStyle.BLUE))
        assertEquals(26, orange.first().count)
        assertEquals(36, blue.first().count)
        assertEquals(first.plusDays(4), orange.first().days.last().date)
        assertEquals(first.plusDays(6), blue.first().days.last().date)
        for (result in listOf(orange, blue)) {
            assertEquals(report.expenseCents, result.sumOf { it.expense })
            assertEquals(report.transactionCount, result.sumOf { it.count })
            assertEquals(counts, result.flatMap { page -> page.days.map { it.slice.lines.size } })
            assertTrue(result.flatMap { it.days }.none { it.slice.continuation })
        }
    }

    @Test fun oversizedDayCountsEachAmountOnceAndShowsTheDayTotalsOnItsLastPageOnly() {
        val income = bill(0, 25700).copy(title = "工资", type = EntryType.INCOME, incomeSource = "salary")
        val report = snapshot(List(96) { bill(0) } + income)
        for (style in listOf(PdfStyle.CITRUS, PdfStyle.BLUE)) {
            val result = pages(report.copy(pdfStyle = style))
            assertTrue(result.size > 1)
            assertEquals(report.incomeCents, result.sumOf { it.income })
            assertEquals(report.expenseCents, result.sumOf { it.expense })
            assertEquals(report.transactionCount, result.sumOf { it.count })
            val last = result.last().days.single()
            assertTrue(last.slice.continuation)
            assertEquals(2, last.slice.summaryLines)
            assertEquals(listOf(25700L, -72000L), last.totals)
            assertTrue(result.dropLast(1).all { it.days.single().slice.summaryLines == 0 })
            val limit = if (style == PdfStyle.CITRUS) 626f else 649f
            assertTrue(result.all { page -> page.days.sumOf { it.height.toDouble() } * page.scale <= limit + .01 })
        }
    }

    @Test fun allFourColumnTemplatesRespectHiddenFieldsAndSkipNoteOnlyDays() {
        val personal = bill(0).copy(placeName = "不显示店铺", note = "不显示备注",
            routeOrigin = "起点", routeDestination = "终点")
        val income = bill(1, 1350L).copy(type = EntryType.INCOME, title = "稿费", incomeSource = "salary")
        val note = bill(2).copy(type = EntryType.NOTE, amountCents = 0L, title = "日记")
        val report = snapshot(listOf(personal, income, note)).copy(options = BillExportOptions.Analysis)
        for (style in PdfStyle.entries) {
            val days = pages(report.copy(pdfStyle = style)).single().days
            assertEquals(2, days.size)
            assertTrue(days.all { it.totals.isEmpty() && it.slice.summaryLines == 0 })
            assertEquals(listOf(PdfLine(PdfLineKind.ITEM, "午饭", cents = -750L),
                PdfLine(PdfLineKind.ITEM, "稿费", cents = 1350L)), days.flatMap { it.slice.lines })
        }
    }

    @Test fun firstOnlyUsesTheSamePaginationAndRowHeightsAsTheWrittenDocument() {
        val sample = snapshot(List(76) { bill(it / 10) }).copy(options = BillExportOptions.Analysis)
        for (style in PdfStyle.entries) {
            val report = sample.copy(pdfStyle = style)
            val all = pages(report)
            val preview = pdfLedgerPages(report, firstOnly = true) { text, _ -> listOf(text) }
            assertTrue(all.size > 1)
            assertEquals(all.first(), preview.single())
        }
    }

    @Test fun longAnnotationsContinueWithoutASecondChargeOrRepeatedTime() {
        val personal = bill(0).copy(placeName = "门店", note = "长备注🍊".repeat(120))
        val report = snapshot(listOf(personal)).copy(pdfStyle = PdfStyle.BLUE)
        val result = pages(report, 5)
        assertTrue(result.size > 1)
        val lines = result.flatMap { it.days }.flatMap { it.slice.lines }
        assertEquals(listOf(-750L), lines.mapNotNull { it.cents })
        assertEquals(listOf("11:05"), lines.mapNotNull { it.time.takeIf(String::isNotEmpty) })
        assertEquals(personal.note, lines.filter { it.kind == PdfLineKind.NOTE }.joinToString("") { it.title })
        assertEquals(1, result.sumOf { it.count })
        assertEquals(personal.amountCents, result.sumOf { it.expense })
    }
}

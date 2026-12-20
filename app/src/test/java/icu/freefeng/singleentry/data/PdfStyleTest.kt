package icu.freefeng.singleentry.data

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class PdfStyleTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val start = LocalDate.of(2026, 12, 1)
    private fun sample(date: LocalDate, amount: Long, type: EntryType = EntryType.EXPENSE) =
        LedgerEntry(title = "午餐", amountCents = amount, type = type,
            timestamp = date.atTime(12, 0).atZone(zone).toInstant().toEpochMilli())
            .withExpenseTags(listOf("multi:meals:包子", "multi:drinks:奶茶"))
    private fun report(first: LocalDate, last: LocalDate, rows: List<LedgerEntry>) =
        billExportSnapshot(rows, BillExportRange(first, last), last, zone)

    @Test fun openingAnotherExportDefaultsToCWithoutChangingRowsOrOtherFormats() {
        val original = report(start, start, listOf(sample(start, 1600)))
        assertEquals(listOf("A", "B", "C"), PdfStyle.entries.map { it.letter })
        assertEquals(PdfStyle.NOTEBOOK, original.pdfStyle)
        assertTrue(original.usesNotebookColumns())
        val alternative = original.copy(pdfStyle = PdfStyle.BLUE)
        assertFalse(alternative.usesNotebookColumns())
        assertSame(original.entries, alternative.entries)
        assertEquals(CsvBillManager.buildContent(original), CsvBillManager.buildContent(alternative))
        assertEquals(PdfStyle.NOTEBOOK, original.pdfStyle)
        assertFalse(original.copy(options = BillExportOptions.Analysis).usesNotebookColumns())
    }

    @Test fun dailyAndAnnualChartsIncludeEmptyDaysAndEndAtTheActualCutoff() {
        val last = start.plusDays(16)
        val sample = report(start, last, listOf(sample(start, 501), sample(start, 201),
            sample(last, 900), sample(last, 3000, EntryType.INCOME)))
        val series = pdfSeries(sample)
        assertEquals(17, series.size)
        assertEquals(702L, series.first().cents)
        assertEquals(0L, series[1].cents)
        assertEquals("17", series.last().label)
        assertEquals(sample.expenseCents, series.sumOf { it.cents })
        val jan = start.withDayOfYear(1)
        val annual = report(jan, last, listOf(sample(jan, 215), sample(last, 312)))
        assertEquals(12, pdfSeries(annual).size)
        assertEquals(527L, pdfSeries(annual).sumOf { it.cents })
    }

    @Test fun longPeriodsHaveBoundedBucketsAndIncomeOnlyReportsUseIncome() {
        val last = start.plusYears(27)
        val series = pdfSeries(report(start, last, listOf(sample(start, 753, EntryType.INCOME),
            sample(last, 278, EntryType.INCOME))))
        assertTrue(series.size in 2..12)
        assertEquals(1031L, series.sumOf { it.cents })
        assertEquals("3.34", pdfAverage(1001L, 3))
    }

    @Test fun groupingIsDisjointAndRespectsFieldPrivacy() {
        val result = report(start, start, listOf(sample(start, 701), sample(start, 565)))
        assertEquals(listOf("正餐主食" to 1266L), pdfGroups(result))
        assertTrue(pdfGroups(result.copy(options = result.options.copy(includeTags = false))).isEmpty())
        val groups = List(10) { i -> "Category $i" to 100L }
        val visible = groupsWithRemainder(groups, 6)
        assertEquals(6, visible.size)
        assertEquals(500L, visible.last().second)
        assertEquals(1000L, visible.sumOf { it.second })
    }

    @Test fun notesAndLongDaysDoNotLeaveAnExtraNearlyEmptyOrangePage() {
        val counts = listOf(4,8,3,6,5,2,8,3,4,13,4,10,15,2,3,10,1)
        val rows = counts.flatMapIndexed { i, count ->
            List(count) { n ->
                sample(start.plusDays(i.toLong()), 100L).copy(note = if (i in 9..10 && n == 1) "附注" else "")
            }
        }
        val data = report(start, start.plusDays(16), rows).copy(pdfStyle = PdfStyle.CITRUS)
        val pages = pdfLedgerPages(data) { s, _ -> listOf(s) }
        assertEquals(4, pages.size)
        assertEquals(101, pages.sumOf { it.count })
        assertTrue(pages.all { it.scale >= .9f && it.days.sumOf { d -> d.height.toDouble() } * it.scale < 626.01 })
    }
}

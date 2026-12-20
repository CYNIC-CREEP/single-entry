package icu.freefeng.singleentry.data

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class PdfNotebookDetailsTest {
    private val day = LocalDate.of(2026, 1, 1)
    private fun payment(number: Int, date: LocalDate = day, extra: Int = 0) = NotebookItem(date,
        listOf(PdfLine(PdfLineKind.ITEM, "项目$number", cents = -100L)) +
            List(extra) { PdfLine(PdfLineKind.NOTE, "备注$it") })

    private fun assertFits(columns: List<NotebookColumn>) {
        for (column in columns) {
            assertTrue(column.rowHeight in 22f..39f)
            assertTrue(column.height <= column.capacity + 0.001f)
            assertTrue(column.groups.isNotEmpty())
        }
    }

    @Test fun evenlySizedDaysBalanceWithoutSplittingOrChangingOrder() {
        val rows = List(12) { index ->
            List(6) { payment(index * 6 + it, day.plusDays(index.toLong())) }
        }.flatten()
        val columns = notebookColumns(rows, summary = true)
        assertFits(columns)
        assertEquals(4, columns.size)
        assertTrue(columns.all { it.groups.size == 3 && !it.fromPrevious && !it.toNext })
        assertEquals(rows, columns.flatMap { it.items })
        assertTrue(columns.all { notebookTotal(it.items) == "¥18.00" })
    }

    @Test fun aBusyDayContinuesAcrossColumnsAndPagesWithoutDroppingAnyPayment() {
        val rows = List(85) { payment(it, extra = it % 3) }
        val columns = notebookColumns(rows, summary = true)
        assertFits(columns)
        assertTrue(columns.size >= 4 && columns.size % 2 == 0)
        assertFalse(columns.first().fromPrevious)
        assertFalse(columns.last().toNext)
        assertTrue(columns.zipWithNext().all { (left, right) -> left.toNext && right.fromPrevious })
        assertEquals(rows, columns.flatMap { it.items })
        assertEquals("¥85.00", notebookTotal(columns.flatMap { it.items }))
    }

    @Test fun evenAnOversizedRecordPreservesEveryLineAndShowsTheAmountOnce() {
        val huge = payment(1, extra = 99)
        val columns = notebookColumns(listOf(huge), summary = false)
        assertFits(columns)
        assertTrue(columns.size > 1)
        val items = columns.flatMap { it.items }
        assertEquals(huge.lines, items.flatMap { it.lines })
        assertEquals(listOf(-100L), items.mapNotNull { it.amount })
        assertTrue(columns.drop(1).all { notebookTotal(it.items).isEmpty() })
        assertEquals(1, notebookColumns(listOf(payment(1), payment(2)), summary = true, single = true).size)
        assertTrue(notebookColumns(emptyList(), true).isEmpty())
    }

    @Test fun optionalFieldsAndDailyNotesDoNotAffectTransactionCountsOrTotals() {
        val fields = BillExportOptions.Analysis.copy(includeSummary = true)
        fun block(row: LedgerEntry, options: BillExportOptions) = NotebookItem(day,
            pdfEntryLines(row, options, ZoneId.of("Asia/Shanghai")) { value, _ -> value.lines() })
        val purchase = LedgerEntry(title = "午饭", amountCents = 2250, placeName = "地点甲",
            note = "备注乙", category = "multi:meals:包子", routeDestination = "终点丙")
        val note = purchase.copy(type = EntryType.NOTE, title = "日记", amountCents = 0)
        val salary = purchase.copy(type = EntryType.INCOME, title = "工资", amountCents = 350000)
        val reduced = listOf(purchase, note, salary).map { block(it, fields) }
        val items = notebookColumns(reduced, true, single = true).single().items
        assertEquals(2, items.size)
        assertEquals(PdfLine(PdfLineKind.ITEM, "午饭", cents = -2250), items.first().lines.single())
        assertEquals("支 ¥22.50   收 ¥3,500.00", notebookTotal(items))
        val complete = listOf(purchase, note, salary).map { block(it, BillExportOptions()) }
        assertEquals(notebookTotal(items), notebookTotal(complete))
        assertTrue(complete[1].lines.all { it.kind == PdfLineKind.DAY_NOTE })
    }

    @Test fun pageHeadingsDisambiguateMonthAndYearBoundaries() {
        assertEquals("1 月 1 日", notebookSpan(day, day))
        assertEquals("1 月 1 日至 5 日", notebookSpan(day, day.plusDays(4)))
        assertEquals("1 月 1 日至 2 月 1 日", notebookSpan(day, day.plusMonths(1)))
        assertEquals("2025-12-31 至 2026-01-01", notebookSpan(day.minusDays(1), day))
    }
}

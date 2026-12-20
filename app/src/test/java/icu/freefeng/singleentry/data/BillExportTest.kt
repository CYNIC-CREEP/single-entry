package icu.freefeng.singleentry.data

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.zip.ZipInputStream

class BillExportTest {
    @get:Rule val temporaryFolder = TemporaryFolder()
    private val zone = ZoneId.of("Asia/Shanghai")
    private val start = LocalDate.of(2024, 12, 31)
    private val end = LocalDate.of(2025, 1, 1)
    private val first = start.atStartOfDay(zone).toInstant().toEpochMilli()
    private val last = end.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
    private val expense = LedgerEntry(
        title = "3月1日车票 2张", amountCents = 1001, timestamp = first, category = "multi:meals:炒饭",
        multiLevelCategories = listOf("multi:meals:炒饭", "multi:drinks:咖啡")
    )
    private val income = LedgerEntry(title = "稿酬/工资", amountCents = 2389, type = EntryType.INCOME, timestamp = last)
    private val note = LedgerEntry(title = "下次出行 2025-03-12\n支出：￥-50.00  车票 50", amountCents = 0,
        type = EntryType.NOTE, timestamp = first + 1)
    private val range = BillExportRange(start, end)
    private val snapshot = billExportSnapshot(listOf(income, note, expense), range, end, zone)

    @Test fun previewIncludesBothBoundaryInstantsButNotFutureDaysAndFreezesItsRows() {
        val rows = mutableListOf(income, expense.copy(timestamp = last + 1), note, expense.copy(timestamp = first - 1), expense)
        val result = billExportSnapshot(rows, range.copy(end = end.plusDays(20)), end, zone)
        rows.clear()
        assertEquals(range, result.range)
        assertEquals(listOf(expense, note, income), result.entries)
        assertEquals(listOf(start, end), result.byDay.keys.toList())
        assertEquals(2, result.transactionCount)
        assertEquals(1, result.noteCount)
        assertEquals(1001L, result.expenseCents)
        assertEquals(2389L, result.incomeCents)
        assertEquals(1388L, result.balanceCents)
        assertEquals(501L, result.dailyExpenseCents)
        assertEquals(2L, result.calendarDays)
        assertEquals(2, result.activeDays)
    }

    @Test fun monthAndYearUseElapsedCalendarDaysAndOnlyFullMonthsApplyTheMonthlyBudget() {
        val feb = BillExportRange(LocalDate.of(2024, 2, 1), LocalDate.of(2024, 2, 29), BillExportPeriod.MONTH)
        val settings = AppPreferences(monthlyBudgetByMonth = mapOf("2024-02" to 123.45))
        val purchase = expense.copy(timestamp = feb.start.atStartOfDay(zone).toInstant().toEpochMilli())
        val partial = billExportSnapshot(listOf(purchase), feb, feb.start.plusDays(2), zone)
        assertEquals(3L, partial.calendarDays)
        assertEquals(334L, partial.dailyExpenseCents)
        assertNull(partial.fullMonthBudget(settings))
        val complete = billExportSnapshot(listOf(purchase), feb, end, zone)
        assertEquals(12345L, complete.fullMonthBudget(settings))
        assertEquals(29L, complete.calendarDays)
        assertEquals("2024年2月账单.pdf", complete.fileName(BillExportFormat.PDF))
        assertNull(complete.copy(range = feb.copy(period = BillExportPeriod.CUSTOM)).fullMonthBudget(settings))
        val year = BillExportRange(feb.start.withDayOfYear(1), start, BillExportPeriod.YEAR)
        val annual = billExportSnapshot(listOf(purchase), year, feb.end, zone)
        assertEquals(60L, annual.calendarDays)
        assertEquals(feb.end, annual.range.end)
        assertNull(annual.fullMonthBudget(settings))
        assertEquals("2024年度账单.xlsx", annual.fileName(BillExportFormat.EXCEL))
        assertEquals(366L, billExportSnapshot(listOf(purchase), year, end, zone).calendarDays)
    }

    @Test fun singleDayAndEmptyRangesAreSafeToPreview() {
        val single = billExportSnapshot(listOf(note, income), BillExportRange(start, start), end, zone)
        assertEquals(1, single.noteCount)
        assertEquals(0, single.activeDays)
        assertEquals(0, single.transactionCount)
        assertEquals(1L, single.calendarDays)
        assertEquals(0L, single.dailyExpenseCents)
        assertEquals("2024-12-31账单.md", single.fileName(BillExportFormat.MARKDOWN))
        val future = billExportSnapshot(listOf(expense), range, start.minusDays(1), zone)
        assertEquals(0L, future.calendarDays)
        assertTrue(future.entries.isEmpty())
        assertEquals(0L, future.dailyExpenseCents)
    }

    @Test fun textAndMarkdownRoundTripsNeverImportNumbersFromNotesOrSummary() {
        assertEquals("2024-12-31至2025-01-01账单.txt", snapshot.fileName(BillExportFormat.TEXT))
        for (content in listOf(MarkdownBillManager.buildContent(snapshot), TextBillManager.buildContent(snapshot))) {
            assertTrue(content.contains("2024年12月31日"))
            assertTrue(content.contains("2025年1月1日"))
            assertTrue(content.contains("日均支出 ￥5.01"))
            assertTrue(content.contains("下次出行"))
            val withSummary = content.replace("收入 ￥23.89", "2023-01-01 本期最高支出 9876\n收入 ￥23.89")
            assertTransactions(BillImportManager.parseText(withSummary, today = LocalDate.of(2028, 1, 5)))
        }
    }

    @Test fun xlsxKeepsSignedDetailFirstAndSummarySeparate() {
        val bytes = ExcelBillManager.buildWorkbook(snapshot)
        val sheets = mutableListOf<String>()
        ZipInputStream(bytes.inputStream()).use { zip ->
            while (true) {
                val file = zip.nextEntry ?: break
                if (file.name.startsWith("xl/worksheets/")) sheets += zip.readBytes().toString(Charsets.UTF_8)
            }
        }
        assertEquals(2, sheets.size)
        assertTrue("2024-12-31 00:00" in sheets.first())
        assertTrue("2025-01-01 23:59" in sheets.first())
        assertTrue("<v>-10.01</v>" in sheets.first())
        assertTrue("<v>23.89</v>" in sheets.first())
        assertTrue("<v>5.01</v>" in sheets.last())
        assertTrue("<v>13.88</v>" in sheets.last())
        assertTransactions(BillImportManager.readStream(bytes.inputStream(), "账单.xlsx", temporaryFolder.root))
    }

    private fun assertTransactions(preview: BillImportPreview) {
        assertFalse(preview.requiresDate)
        assertTrue(preview.inferredPreviousYearDates.isEmpty())
        assertEquals(listOf(expense.title, income.title), preview.entries.map { it.title })
        assertEquals(listOf(1001L, 2389L), preview.entries.map { it.amountCents })
        assertEquals(listOf(EntryType.EXPENSE, EntryType.INCOME), preview.entries.map { it.type })
        assertEquals(listOf(start, end), preview.entries.map {
            Instant.ofEpochMilli(it.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
        })
    }
}

package icu.freefeng.singleentry.data

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class PdfClosingNoteTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val start = LocalDate.of(2026, 12, 1)
    private val month = BillExportRange(start, start.plusDays(30), BillExportPeriod.MONTH)
    private fun meal(day: Int, cents: Long) = LedgerEntry(
        title = "隐私项目", amountCents = cents, category = "multi:meals:炒饭", placeName = "隐私店名",
        timestamp = start.plusDays(day - 1L).atTime(12, 0).atZone(zone).toInstant().toEpochMilli(),
        note = "隐私备注", routeOrigin = "隐私起点"
    )
    private fun report(vararg rows: LedgerEntry) = billExportSnapshot(rows.toList(), month, month.end, zone)

    @Test fun noPermanentCommentOnCitrusOrWhenSummaryIsOff() {
        val sample = report(meal(1, 2550))
        assertNull(pdfClosingNote(sample.copy(pdfStyle = PdfStyle.CITRUS)))
        for (style in PdfStyle.entries) {
            assertNull(pdfClosingNote(sample.copy(pdfStyle = style, options = sample.options.copy(includeSummary = false))))
            assertNull(pdfClosingNote(sample.copy(pdfStyle = style, options = BillExportOptions.Analysis)))
        }
        assertNull(pdfClosingNote(report(meal(1, 0).copy(type = EntryType.NOTE))))
    }

    @Test fun currentMonthDoesNotClaimToKnowTheRestOfTheMonth() {
        val rows = listOf(meal(1, 12000), meal(2, 399), meal(6, 1599), meal(21, 1500000))
        val partial = billExportSnapshot(rows, month, start.plusDays(16), zone)
        val note = requireNotNull(pdfClosingNote(partial))
        assertEquals("12 月的前 17 天最大的一笔花了 120 元，比其余 2 笔加起来还多。", note)
        assertEquals(note, pdfClosingNote(partial.copy(pdfStyle = PdfStyle.BLUE)))
        assertFalse("隐私" in note)
        assertEquals("12 月只记了一笔支出，花了 3.99 元。", pdfClosingNote(report(rows[1])))
    }

    @Test fun oneDayAndCrossYearReportsUseTheirActualBoundariesAndNeverInventAShop() {
        val first = month.end
        val last = month.end.plusDays(1)
        val income = meal(32, 123456).copy(type = EntryType.INCOME, placeName = null)
        val crossYear = billExportSnapshot(listOf(income), BillExportRange(first, last), last, zone)
        val note = requireNotNull(pdfClosingNote(crossYear))
        assertEquals("2026 年 12 月 31 日到 2027 年 1 月 1 日只记了一笔收入，是 1,234.56 元。", note)
        val day = billExportSnapshot(listOf(meal(31, 600)), BillExportRange(first, first), first, zone)
        assertEquals("12 月 31 日只记了一笔支出，花了 6 元。", pdfClosingNote(day))
    }

    @Test fun smallPaymentsKeepTheirExactCentsAndExcludeIncomeNotesAndTheThreshold() {
        val sample = report(meal(1, 101), meal(2, 1800), meal(3, 1999), meal(4, 2000),
            meal(5, 600000).copy(type = EntryType.INCOME), meal(5, 0).copy(type = EntryType.NOTE))
        assertEquals("12 月有 3 笔花费不到 20 元，加起来是 39 元。", pdfClosingNote(sample))
    }

    @Test fun hiddenTagsAreNeverUsedInACommentEvenBeforeTheInputIsRedacted() {
        val sample = report(meal(1, 4200), meal(2, 4500), meal(3, 4700).copy(category = "multi:travel:高铁"))
        assertEquals("12 月花在「正餐主食」上的钱最多，一共是 87 元。", pdfClosingNote(sample))
        val hidden = sample.copy(options = BillExportOptions.Analysis.copy(includeSummary = true))
        assertEquals("12 月记了 3 笔支出，平均每笔花了 44.67 元。", pdfClosingNote(hidden))
    }

    @Test fun theTwoLargestDaysAreNamedOnlyIfTheyStandOut() {
        val sample = report(meal(1, 2000), meal(3, 2500), meal(5, 3000), meal(10, 8900), meal(17, 9200))
        assertEquals("12 月，10 日和 17 日这两天就花了 181 元。", pdfClosingNote(sample))
        val tied = report(*(1..5).map { meal(it, 2400) }.toTypedArray())
        assertEquals("12 月记了 5 笔支出，平均每笔花了 24 元。", pdfClosingNote(tied))
    }

    @Test fun theBlueNoteFollowsTheLastSubtotalAndDoesNotCreateAPage() {
        val rows = List(80) { meal(1, 1200).copy(placeName = null, routeOrigin = null, note = "") }
        val source = billExportSnapshot(rows, month, month.end, zone).copy(pdfStyle = PdfStyle.BLUE)
        fun pages(snapshot: BillExportSnapshot) = pdfLedgerPages(snapshot) { text, _ -> listOf(text) }
        val result = pages(source)
        val withAnalysis = source.copy(options = source.options.copy(aiAnalysis = true), aiText = "首页专用解读。")
        assertEquals(result, pages(withAnalysis))
        assertTrue(result.size > 1)
        assertTrue(result.dropLast(1).all { it.note == null })
        assertEquals(pdfClosingNote(source), result.last().note)
        assertEquals(rows.size, result.sumOf { it.count })
        val last = result.last()
        val subtotalY = 111 + last.days.sumOf { it.height.toDouble() } * last.scale + 17
        assertTrue(subtotalY + 7 < 744)
        val plain = pages(source.copy(options = BillExportOptions.Analysis))
        assertEquals(result.size, plain.size)
        assertTrue(plain.all { it.note == null })
        assertTrue(pages(source.copy(pdfStyle = PdfStyle.CITRUS)).all { it.note == null })
    }

    @Test fun aNotebookPageFitsItsExistingColumnsAndLongNotesAboveTheClosingBand() {
        val wrapped = NotebookItem(start, listOf(PdfLine(PdfLineKind.ITEM, "午饭", cents = -500L)) +
            List(85) { PdfLine(PdfLineKind.NOTE, "第 $it 行") })
        val columns = notebookColumns(listOf(wrapped), summary = true)
        val height = columns.maxOf { it.height }
        val scale = notebookSpacing(height, closing = true)
        assertTrue(scale in .92f..1f)
        assertTrue(114f + height * scale + 4f + 12f + 7f < 744f)
        assertEquals(1f, notebookSpacing(height, closing = false), 0f)
        assertEquals(1f, notebookSpacing(400f, closing = true), 0f)
        assertEquals(600f, 650f * notebookSpacing(650f, closing = true), .001f)
        assertEquals(wrapped.lines, columns.flatMap { it.items }.flatMap { it.lines })
    }
}

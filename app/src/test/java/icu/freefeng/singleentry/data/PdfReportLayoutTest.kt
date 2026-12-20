package icu.freefeng.singleentry.data

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class PdfReportLayoutTest {
    @Test fun analysisKeepsTrailingPunctuationAndAmountsWithTheText() {
        val text = "这段时间一共花了650.43元，最大一笔是202.03元。"
        for (width in listOf(11, 15, text.length - 1)) {
            val lines = pdfAnalysisLines(text) { _, _ -> width }
            assertEquals(text, lines.joinToString(""))
            assertTrue(lines.all { it.length <= width && it.first() !in "。，、" })
            assertTrue(lines.any { "650.43" in it })
            assertTrue(lines.any { "202.03" in it })
            assertTrue(lines.last().length > 1)
        }
    }

    private val zone = ZoneId.of("Asia/Shanghai")
    private val day = LocalDate.of(2026, 12, 17)
    private val row = LedgerEntry(
        title = "午饭", amountCents = 1560L, timestamp = day.atTime(12, 5).atZone(zone).toInstant().toEpochMilli(),
        category = "multi:meals:炒饭", multiLevelCategories = listOf("multi:meals:炒饭", "multi:drinks:咖啡")
    )
    private val diary = row.copy(type = EntryType.NOTE, title = "今天散步", amountCents = 0L)
    private val options = BillExportOptions()

    private fun lines(entry: LedgerEntry, fields: BillExportOptions = options, width: Int = 100) =
        pdfEntryLines(entry, fields, zone) { text, _ -> pdfWrap(text) { _, _ -> width } }

    private fun snapshot(vararg entries: LedgerEntry) =
        billExportSnapshot(entries.toList(), BillExportRange(day, day), day, zone)

    @Test fun generatedRowsHaveEqualOuterGapsForSingleAndMultipleAmounts() {
        for (size in listOf(1, 2, 9)) {
            val slice = pdfDaySlices(List(size) { lines(row) }, if (size == 1) 1 else 3, 698).single()
            val step = PdfLineKind.ITEM.height
            val first = slice.inset + step / 2f
            val last = first + (size - 1) * step
            for ((top, bottom) in listOf(-8 to 1, -7 to 0, -6 to 2)) {
                val fromTop = pdfBaseline(first, top, bottom) + top
                val fromBottom = slice.height - (pdfBaseline(last, top, bottom) + bottom)
                assertEquals(fromTop, fromBottom, 0.001f)
                assertTrue(fromTop > 0f)
            }
        }
    }

    @Test fun inlineNotesAndDailyNotesHaveIndependentRowsAndNoExtraBlankLine() {
        val original = row.copy(placeName = "小店", note = "第一行\n第二行")
        val blocks = listOf(lines(original), lines(row), lines(diary))
        val slice = pdfDaySlices(blocks, 1, 698).single()
        assertEquals(listOf("午饭", "小店", "第一行", "第二行", "午饭", "今天散步"), slice.lines.map { it.title })
        assertEquals(listOf(-1560L, -1560L), slice.lines.mapNotNull { it.cents })
        assertEquals(2 * 22 + 16 + 2 * 16 + 18, slice.height)
        assertEquals(0f, slice.inset, 0f)
        assertEquals(PdfLineKind.DAY_NOTE, slice.lines.last().kind)
        assertEquals("12:05", slice.lines.first().time)
        assertEquals("炒饭、咖啡", slice.lines.first().tag)
        assertEquals("第一行第二行", slice.lines.filter { it.kind == PdfLineKind.NOTE }.joinToString("") { it.title })
    }

    @Test fun disablingFieldsRemovesNotesRoutesTagsPlacesAndClockEvenForAnUnfilteredInput() {
        val personal = row.copy(note = "备注内容", placeName = "某店", routeOrigin = "甲", routeDestination = "乙")
        val minimal = BillExportOptions.Analysis
        assertEquals(listOf(PdfLine(PdfLineKind.ITEM, row.title, cents = -1560L)), lines(personal, minimal))
        assertTrue(lines(diary, minimal).isEmpty())
        val placeOnly = lines(personal, minimal.copy(includePlaces = true))
        assertEquals("某店 · 甲 → 乙", placeOnly.last().title)
        assertEquals(2, placeOnly.size)
        val income = lines(row.copy(type = EntryType.INCOME, incomeSource = "salary")).single()
        assertEquals("工资", income.tag)
        assertEquals(1560L, income.cents)
    }

    @Test fun wrappingPreservesLineBreaksAndWholeCharactersIncludingNarrowColumns() {
        val text = "账🍊单\r\n\n尾"
        val lines = pdfWrap(text) { _, _ -> 1 }
        assertEquals(listOf("账", "🍊", "单", "", "尾"), lines)
        assertEquals(listOf("🍊", "a"), pdfWrap("🍊a") { _, _ -> 0 })
    }

    @Test fun oversizedEntrySpansPagesWithoutClippingOrRepeatingAmountsAndSummaries() {
        val original = row.copy(title = "长标题".repeat(50), note = "很长的备注".repeat(90))
        val block = lines(original, width = 5)
        val pages = pdfDaySlices(listOf(block), 3, 100)
        assertTrue(pages.size > 2)
        assertFalse(pages.first().continuation)
        assertTrue(pages.drop(1).all { it.continuation })
        assertTrue(pages.all { it.height <= 100 && it.lines.isNotEmpty() })
        assertEquals(block, pages.flatMap { it.lines })
        assertEquals(listOf(-1560L), block.mapNotNull { it.cents })
        assertEquals(original.title, block.filter { it.kind == PdfLineKind.ITEM }.joinToString("") { it.title })
        assertEquals(original.note, block.filter { it.kind == PdfLineKind.NOTE }.joinToString("") { it.title })
        assertEquals(3, pages.sumOf { it.summaryLines })
        assertEquals(3, pages.last().summaryLines)
    }

    @Test fun shortBillsStayWholeAndTheLastNoteTravelsWithItsPayment() {
        val annotated = lines(row.copy(note = "一条备注"))
        val blocks = listOf(lines(row), lines(row), annotated, lines(diary))
        val pages = pdfDaySlices(blocks, 1, 90)
        assertEquals(2, pages.size)
        assertEquals(annotated + lines(diary), pages.last().lines)
        assertEquals(blocks.flatten(), pages.flatMap { it.lines })
        assertTrue(pdfDaySlices(emptyList(), 0, 90).isEmpty())
    }

    @Test fun zeroValuedHabitsAreOmittedAndTheDiningThresholdIsExclusive() {
        assertNull(pdfHabitSummary(snapshot(row.copy(amountCents = 7000))))
        val report = snapshot(row.copy(amountCents = 7001))
        val habits = requireNotNull(pdfHabitSummary(report))
        assertTrue("大餐 1 次" in habits)
        assertFalse("购物" in habits)
        assertNull(pdfHabitSummary(report.copy(options = options.copy(includeTags = false))))
        assertNull(pdfHabitSummary(report.copy(options = options.copy(includeSummary = false))))
    }

    @Test fun pdfAnalysisRequiresBothSummaryAndExplicitOptIn() {
        val enabled = options.copy(aiAnalysis = true)
        val report = snapshot(row.copy(placeName = "小店")).copy(options = enabled, aiText = "**小店**\n共计 1 笔")
        assertEquals("小店 共计 1 笔", pdfAnalysisText(report))
        for (hidden in listOf(options, enabled.copy(includeSummary = false))) {
            assertEquals("", pdfAnalysisText(report.copy(options = hidden)))
        }
    }
}

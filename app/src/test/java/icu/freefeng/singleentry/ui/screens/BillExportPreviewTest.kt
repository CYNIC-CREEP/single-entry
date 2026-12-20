package icu.freefeng.singleentry.ui.screens

import icu.freefeng.singleentry.data.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class BillExportPreviewTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val day = LocalDate.of(2026, 12, 17)
    private val requested = BillExportRange(day.withDayOfMonth(1), day.withDayOfMonth(31), BillExportPeriod.MONTH)
    private val fields = BillExportOptions()
    private val row = LedgerEntry(
        title = "拿铁", amountCents = 1800, timestamp = day.atTime(9, 5).atZone(zone).toInstant().toEpochMilli(),
        placeName = "咖啡店", note = "少糖", category = "multi:drinks:咖啡"
    )

    @Test fun homeClockPreferenceOnlyChangesPreviewAndNeverTheFile() {
        val preview = billExportSnapshot(listOf(row), requested, day, zone, fields.previewFilter())
        val entry = preview.entries.single()
        assertEquals("咖啡 · 咖啡店", exportPreviewDetails(entry, zone, fields, false))
        assertEquals("09:05 · 咖啡 · 咖啡店", exportPreviewDetails(entry, zone, fields, true))
        val hidden = fields.copy(includeTime = false)
        assertEquals("咖啡 · 咖啡店", exportPreviewDetails(entry, zone, hidden, true))
        assertTrue("09:05" in CsvBillManager.buildContent(preview.copy(options = fields.forFormat(BillExportFormat.CSV))))
        assertFalse("09:05" in CsvBillManager.buildContent(preview.copy(options = hidden.forFormat(BillExportFormat.CSV))))
    }

    @Test fun omittedFieldsHaveNoDanglingSeparatorsOrInferredTags() {
        val place = fields.copy(includeTags = false)
        assertEquals("咖啡店", exportPreviewDetails(row, zone, place, false))
        assertEquals("09:05 · 咖啡店", exportPreviewDetails(row, zone, place, true))
        assertEquals("咖啡", exportPreviewDetails(row, zone, fields.copy(includePlaces = false), false))
        assertEquals("", exportPreviewDetails(row, zone, BillExportOptions.Analysis, true))
        assertEquals("", exportPreviewDetails(row.copy(type = EntryType.NOTE), zone, fields, true))
    }

    @Test fun switchingFormatsReusesRowsButAppliesTheNewFileOptions() {
        val input = fields.copy(aiAnalysis = true)
        val preview = billExportSnapshot(listOf(row), requested, day, zone, fields.previewFilter())
        for (format in BillExportFormat.entries) {
            val options = input.forFormat(format)
            assertEquals(fields.previewFilter(), options.previewFilter())
            assertTrue(preview.canExport(requested, day, options))
            assertEquals(format != BillExportFormat.CSV, options.includeSummary)
            assertFalse(options.aiAnalysis)
        }
        assertEquals("MD", BillExportFormat.MARKDOWN.label)
        assertEquals("md", BillExportFormat.MARKDOWN.extension)
        assertEquals("text/markdown", BillExportFormat.MARKDOWN.mimeType)
    }

    @Test fun visiblePreviousPeriodCannotBeExportedDuringRefresh() {
        val preview = billExportSnapshot(listOf(row), requested, day, zone, fields.previewFilter())
        assertEquals(day, preview.range.end)
        assertTrue(preview.canExport(requested, day, fields))
        assertFalse(preview.canExport(requested, day.plusDays(1), fields))
        assertFalse(preview.canExport(requested.copy(start = day), day, fields))
        assertFalse(preview.canExport(requested.copy(period = BillExportPeriod.CUSTOM), day, fields))
        assertFalse(preview.canExport(requested, day, fields.copy(includePlaces = false)))
        assertFalse(preview.canExport(requested, day, fields.copy(includeTags = false)))
        assertFalse(preview.canExport(requested, day, fields.copy(includeNotes = false)))
        assertFalse(billExportSnapshot(emptyList(), requested, day, zone).canExport(requested, day, fields))
    }
}

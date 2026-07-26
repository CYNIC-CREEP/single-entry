package icu.freefeng.singleentry.data

import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExcelBillManagerTest {
    @Test
    fun buildsRealOfficeOpenXmlWorkbookWithSignedAmounts() {
        val workbook = ExcelBillManager.buildWorkbook(
            listOf(
                LedgerEntry(
                    title = "午饭 & 饮料",
                    amountCents = 1850,
                    category = "meal",
                    placeName = "食堂",
                    note = "少辣"
                ),
                LedgerEntry(
                    title = "工资",
                    amountCents = 50000,
                    type = EntryType.INCOME,
                    incomeSource = "salary"
                )
            )
        )
        val parts = linkedMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(workbook)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                parts[entry.name] = zip.readBytes().toString(Charsets.UTF_8)
                entry = zip.nextEntry
            }
        }

        assertTrue(parts.keys.containsAll(EXPECTED_PARTS))
        val sheet = parts.getValue("xl/worksheets/sheet1.xml")
        assertTrue(sheet.contains("日期"))
        assertTrue(sheet.contains("金额（元）"))
        assertTrue(sheet.contains("午饭 &amp; 饮料"))
        assertTrue(sheet.contains("<v>-18.50</v>"))
        assertTrue(sheet.contains("<v>500.00</v>"))
        assertTrue(sheet.contains("食堂"))
        assertEquals("2026年7月账单.xlsx", ExcelBillManager.fileName("2026-07"))
    }

    private companion object {
        val EXPECTED_PARTS = setOf(
            "[Content_Types].xml",
            "_rels/.rels",
            "xl/workbook.xml",
            "xl/_rels/workbook.xml.rels",
            "xl/styles.xml",
            "xl/worksheets/sheet1.xml"
        )
    }
}

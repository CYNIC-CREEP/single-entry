package icu.freefeng.singleentry.data

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.ZoneId
import java.util.zip.ZipInputStream

class BillExportOptionsTest {
    @get:Rule val temporaryFolder = TemporaryFolder()
    private val zone = ZoneId.of("Asia/Shanghai")
    private val date = LocalDate.of(2026, 12, 17)
    private val range = BillExportRange(date, date)
    private val time = date.atTime(15, 45).atZone(zone).toInstant().toEpochMilli()
    private val expense = LedgerEntry(id = 1, title = "午饭", amountCents = 2001, timestamp = time,
        placeId = 3, placeName = "私有店名", routeOrigin = "私有出发地", routeDestination = "私有终点",
        note = "私有逐笔备注\n支出：￥-90.12  不能导入", singleLevelCategory = "meal")
        .withExpenseTags(listOf("multi:meals:炒饭", "multi:drinks:咖啡"))
    private val income = LedgerEntry(id = 2, title = "进账", amountCents = 300000, type = EntryType.INCOME,
        timestamp = time + 1, category = "income", incomeSource = "salary")
    private val note = LedgerEntry(id = 3, title = "私有日备注", type = EntryType.NOTE, amountCents = 0,
        timestamp = time + 2, note = "私有附注，100")
    private fun preview(options: BillExportOptions = BillExportOptions()) =
        billExportSnapshot(listOf(expense, income, note), range, date, zone, options)

    private fun workbookParts(snapshot: BillExportSnapshot): Map<String, String> {
        val files = mutableMapOf<String, String>()
        ZipInputStream(ExcelBillManager.buildWorkbook(snapshot).inputStream()).use { zip ->
            while (true) {
                val next = zip.nextEntry ?: break
                files[next.name] = zip.readBytes().toString(Charsets.UTF_8)
            }
        }
        return files
    }

    private fun formats(snapshot: BillExportSnapshot) = listOf(
        MarkdownBillManager.buildContent(snapshot), TextBillManager.buildContent(snapshot),
        CsvBillManager.buildContent(snapshot), workbookParts(snapshot).values.joinToString()
    )

    @Test fun analysisKeepsOnlyFourColumnsAndDropsPrivateValuesFromTheSnapshot() {
        val data = preview(BillExportOptions.Analysis).copy(aiText = "私有分析")
        assertEquals(2, data.entries.size)
        assertEquals(0, data.noteCount)
        assertEquals(2001L, data.expenseCents)
        for (entry in data.entries) {
            assertNull(entry.placeName)
            assertNull(entry.placeId)
            assertNull(entry.routeOrigin)
            assertNull(entry.routeDestination)
            assertNull(entry.incomeSource)
            assertNull(entry.singleLevelCategory)
            assertNull(entry.multiLevelCategory)
            assertTrue(entry.category.isBlank() && entry.multiLevelCategories.isEmpty() && entry.note.isBlank())
        }
        val csv = CsvBillManager.buildContent(data)
        assertEquals("日期,账单名,收入金额,支出金额\r\n2026-12-17,午饭,,20.01\r\n2026-12-17,进账,3000.00,\r\n", csv)
        val parts = workbookParts(data)
        assertFalse(parts.containsKey("xl/worksheets/sheet2.xml"))
        assertTrue(parts.values.none { it.contains("sheet2.xml") })
        val sheet = parts.getValue("xl/worksheets/sheet1.xml")
        assertTrue("A1:D3" in sheet && "<v>20.01</v>" in sheet && "<v>3000.00</v>" in sheet)
        assertFalse("<v>-20.01</v>" in sheet)
        assertTrue(TextBillManager.buildContent(data).startsWith("日期\t账单名\t收入金额\t支出金额\n"))
        assertTrue(MarkdownBillManager.buildContent(data).startsWith("| 日期 | 账单名 | 收入金额 | 支出金额 |"))
        for (content in formats(data)) {
            listOf("私有", "标签", "咖啡", "炒饭", "工资", "汇总", "日均", "结余", "15:45", "备注", "地点").forEach {
                assertFalse("泄露字段 $it", it in content)
            }
        }
    }

    @Test fun analysisRoundTripsEveryTextAndSpreadsheetFormatWithTheCorrectFlow() {
        val data = preview(BillExportOptions.Analysis)
        for ((bytes, extension) in listOf(
            ExcelBillManager.buildWorkbook(data) to "xlsx",
            CsvBillManager.buildContent(data).toByteArray() to "csv",
            TextBillManager.buildContent(data).toByteArray() to "txt",
            MarkdownBillManager.buildContent(data).toByteArray() to "md"
        )) {
            val imported = BillImportManager.readStream(bytes.inputStream(), "账单.$extension", temporaryFolder.root)
            assertFalse(imported.requiresDate)
            assertEquals(listOf(expense.title, income.title), imported.entries.map { it.title })
            assertEquals(listOf(2001L, 300000L), imported.entries.map { it.amountCents })
            assertEquals(listOf(EntryType.EXPENSE, EntryType.INCOME), imported.entries.map { it.type })
        }
    }

    @Test fun optionalFieldsAreIndependentAndDailyNotesNeverTurnIntoTransactions() {
        for (content in formats(preview())) {
            listOf("15:45", "炒饭", "咖啡", "工资", "私有逐笔备注", "私有日备注", "私有附注", "私有店名",
                "私有出发地", "私有终点").forEach { assertTrue("缺少 $it", it in content) }
        }
        val selected = preview(BillExportOptions(includeNotes = false, includeTime = false))
        for (content in formats(selected)) {
            assertTrue("私有店名" in content && "咖啡" in content && "工资" in content)
            assertFalse("备注" in content || "私有附注" in content || "15:45" in content)
        }
        val notesOnly = preview(BillExportOptions(includeTags = false, includePlaces = false, includeSummary = false))
        for (content in formats(notesOnly)) {
            assertTrue("私有日备注" in content && "私有逐笔备注" in content && "15:45" in content)
            assertFalse("私有店名" in content || "咖啡" in content || "工资" in content || "日均支出" in content)
        }
        for (text in formats(notesOnly).take(3)) {
            assertEquals(listOf(expense.title, income.title), BillImportManager.parseText(text).entries.map { it.title })
        }
    }

    @Test fun csvUsesUtf8BomEscapesQuotesMultilineAndSpreadsheetFormulas() {
        val titles = listOf("馄饨,\"小份\"\n两碗", "=1+2", "+7", "-2", "@示例", "'原文", "咖啡|拿铁 & 甜品")
        val rows = titles.mapIndexed { index, title -> expense.copy(id = index.toLong() + 1, title = title, timestamp = time + index) }
        val data = billExportSnapshot(rows, range, date, zone, BillExportOptions.Analysis)
        val stream = ByteArrayOutputStream()
        CsvBillManager.write(data, stream)
        val csv = stream.toByteArray().toString(Charsets.UTF_8)
        assertTrue(csv.startsWith("\uFEFF日期,账单名,收入金额,支出金额\r\n"))
        assertTrue("\"馄饨,\"\"小份\"\"\n两碗\"" in csv)
        for (formula in listOf("=1+2", "+7", "-2", "@示例")) assertTrue(",'$formula," in csv)
        for (source in listOf(csv, TextBillManager.buildContent(data), MarkdownBillManager.buildContent(data))) {
            assertEquals(titles, BillImportManager.parseText(source).entries.map { it.title })
        }
        assertTrue(CsvBillManager.escape("  =1+2").startsWith("'"))
        assertEquals("2026-12-17账单.csv", data.fileName(BillExportFormat.CSV))
    }

    @Test fun csvMultilineReportsOriginalLineNumbersAndRejectsUnclosedFields() {
        val source = "日期,项目,金额\n2026-01-01,\"午饭\n晚饭\",10\n2026-02-30,早餐,8"
        val invalid = assertThrows(IllegalStateException::class.java) { BillImportManager.parseText(source, "明细.csv") }
        assertTrue(invalid.message.orEmpty().contains("第 4 行"))
        val unclosed = assertThrows(IllegalStateException::class.java) {
            BillImportManager.parseText("日期,项目,金额\n2026-01-01,\"午饭,10", "账单.csv")
        }
        assertTrue(unclosed.message.orEmpty().contains("第 2 行"))
    }
}

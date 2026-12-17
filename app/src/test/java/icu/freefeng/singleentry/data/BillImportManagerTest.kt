package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BillImportManagerTest {
    @get:Rule val temporaryFolder = TemporaryFolder()

    @Test
    fun undatedFirstEntryCannotSilentlyUseTodayWhenAnotherDateFollows() {
        val samples = listOf(
            Triple("粘贴板", "\n早餐 5\n2026-03-01 晚饭 8", 2),
            Triple("账单.csv", "日期,项目,支出\n\n,早餐,5\n2026-03-01,晚饭,8", 3),
            Triple("账单.md", "收入：+15 (卖书 5/家教 10)\n**3月1日**\n早餐 5", 1)
        )
        samples.forEach { (name, text, row) ->
            val failure = assertThrows(IllegalStateException::class.java) { BillImportManager.parseText(text, name) }
            assertTrue(failure.message.orEmpty().contains("第 $row 行"))
        }
        assertTrue(BillImportManager.parseText("日期,项目,支出\n,早餐,5\n,晚饭,8", "账单.csv").requiresDate)
    }

    @Test
    fun amountAndDirectionColumnsAreIndependentAndBlankDatesInherit() {
        for (typeHeader in listOf("收支类型", "收入/支出", "收支")) {
            val preview = BillImportManager.parseText(
                "消费时间,项目,$typeHeader,金额（元）\n2026-01-02 12:30,工资,收入,1234\n,早饭,支出,4.5",
                "账单.csv"
            )
            assertEquals(listOf("工资", "早饭"), preview.entries.map { it.title })
            assertEquals(listOf(123400L, 450L), preview.entries.map { it.amountCents })
            assertEquals(listOf(EntryType.INCOME, EntryType.EXPENSE), preview.entries.map { it.type })
            assertTrue(preview.entries.all {
                Instant.ofEpochMilli(it.timestamp).atZone(ZoneId.systemDefault()).toLocalDate() == LocalDate.of(2026, 1, 2)
            })
        }
        val split = BillImportManager.parseText(
            "日期,项目,支出金额,收入金额\n2026/01/02,早餐,3.5,0\n,家教,0,30", "账单.csv"
        )
        assertEquals(listOf(350L, 3000L), split.entries.map { it.amountCents })
        assertEquals(listOf(EntryType.EXPENSE, EntryType.INCOME), split.entries.map { it.type })
    }

    @Test
    fun ambiguousDateCellsCannotBeReadAsPartialMonthDays() {
        for (raw in listOf("12/01/2025", "25-12-01", "2026-01-01x", "2026-01-001", "未知")) {
            val error = assertThrows(IllegalStateException::class.java) {
                BillImportManager.parseText("日期,项目,金额\n$raw,早餐,5", "账单.csv")
            }
            assertTrue(error.message.orEmpty().contains("第 2 行"))
        }
    }

    @Test
    fun textFileReadsUtf8AndLegacyCsvWithoutLeavingTemporaryCopies() {
        for (encoding in listOf(Charsets.UTF_8, charset("GB18030"))) {
            val content = "日期,商品,消费金额\n2026-01-02,早餐,4.5"
            val preview = BillImportManager.readStream(
                content.toByteArray(encoding).inputStream(), "账单.csv", temporaryFolder.root
            )
            assertEquals("早餐", preview.entries.single().title)
            assertEquals(450L, preview.entries.single().amountCents)
            assertTrue(temporaryFolder.root.listFiles().orEmpty().isEmpty())
        }
    }

    @Test
    fun invalidDatesIdentifyTheOriginalLineAndBlockTheEntirePreview() {
        val today = LocalDate.of(2026, 12, 17)
        val loose = assertThrows(IllegalStateException::class.java) {
            BillImportManager.parseText("12月1日\n早餐 5\n\n2026-02-30 晚餐 18", today = today)
        }
        assertTrue(loose.message.orEmpty().contains("第 4 行"))
        assertTrue(loose.message.orEmpty().contains("2026-02-30"))

        val csv = assertThrows(IllegalStateException::class.java) {
            BillImportManager.parseText("日期,项目,金额\n12/1,早餐,5\n\n2月30日,午饭,12", "账单.csv", today)
        }
        assertTrue(csv.message.orEmpty().contains("第 4 行"))
        assertTrue(csv.message.orEmpty().contains("2月30日"))
        assertThrows(IllegalStateException::class.java) {
            BillImportManager.parseText("日期,项目,金额\n2025-02-29,饭,20", "账单.csv", today)
        }
    }

    @Test
    fun yearlessLeapDayIsValidatedAgainstTheResolvedYear() {
        val valid = BillImportManager.parseText("2月29日\n早餐 5", today = LocalDate.of(2025, 1, 3))
        assertEquals(listOf(LocalDate.of(2024, 2, 29)), valid.inferredPreviousYearDates)
        assertThrows(IllegalStateException::class.java) {
            BillImportManager.parseText("2月29日\n早餐 5", today = LocalDate.of(2024, 1, 3))
        }
    }

    @Test
    fun arithmeticAfterTheTitleCannotBecomeADate() {
        val preview = BillImportManager.parseText("晚餐 20-3=17\n拼车 28/2=14")
        assertTrue(preview.requiresDate)
        assertEquals(listOf("晚餐", "拼车"), preview.entries.map { it.title })
        assertEquals(listOf(1700L, 1400L), preview.entries.map { it.amountCents })
    }

    @Test
    fun fileLimitStopsReadingAtTheFirstExcessByteAndRemovesTheCacheFile() {
        val input = object : InputStream() {
            var count = 0
            override fun read(): Int = error("Expected buffered reads")
            override fun read(b: ByteArray, off: Int, len: Int): Int {
                count += len
                check(count <= 20_000_001) { "Read past the input size limit" }
                return len
            }
        }
        val failure = assertThrows(IllegalStateException::class.java) {
            BillImportManager.readStream(input, "账单.xlsx", temporaryFolder.root)
        }
        assertTrue(failure.message.orEmpty().contains("20MB"))
        assertEquals(20_000_001, input.count)
        assertTrue(temporaryFolder.root.listFiles().orEmpty().isEmpty())
    }

    private fun officeArchive(write: ZipOutputStream.() -> Unit): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { it.write() }
        return out.toByteArray()
    }

    private fun ZipOutputStream.part(path: String, xml: String) {
        putNextEntry(ZipEntry(path))
        write(xml.toByteArray())
        closeEntry()
    }

    @Test
    fun cumulativeXmlLimitIncludesSharedStringsAndSkipsUnneededMedia() {
        val zeros = ByteArray(32_000)
        val tooLarge = officeArchive {
            part("xl/sharedStrings.xml", "<sst><si><t>早餐</t></si></sst>")
            putNextEntry(ZipEntry("xl/worksheets/sheet1.xml"))
            repeat(1_000) { write(zeros) }
            closeEntry()
        }
        val failure = assertThrows(IllegalStateException::class.java) {
            BillImportManager.readStream(tooLarge.inputStream(), "账单.xlsx", temporaryFolder.root)
        }
        assertTrue(failure.message.orEmpty().contains("32MB"))
        assertTrue(temporaryFolder.root.listFiles().orEmpty().isEmpty())

        val word = officeArchive {
            putNextEntry(ZipEntry("word/media/image.jpg"))
            repeat(1_001) { write(zeros) }
            closeEntry()
            part("word/document.xml", """<w:document xmlns:w="urn:test"><w:p><w:r><w:t>苹果 </w:t></w:r><w:r><w:t>12</w:t></w:r></w:p></w:document>""")
        }
        val result = BillImportManager.readStream(word.inputStream(), "账单.docx", temporaryFolder.root)
        assertEquals("苹果", result.entries.single().title)
        assertEquals(1200L, result.entries.single().amountCents)
    }

    @Test
    fun repeatedStringReferencesAreBoundedBeforeCreatingALargePreview() {
        val archive = officeArchive {
            part("xl/sharedStrings.xml", "<sst><si><t>" + "x".repeat(32_000) + "</t></si></sst>")
            val references = """<c t="s"><v>0</v></c>""".repeat(1_001)
            part("xl/worksheets/sheet1.xml", "<worksheet><sheetData><row>$references</row></sheetData></worksheet>")
        }
        val error = assertThrows(IllegalStateException::class.java) {
            BillImportManager.readStream(archive.inputStream(), "账单.xlsx", temporaryFolder.root)
        }
        assertTrue(error.message.orEmpty().contains("拆分"))
        assertTrue(temporaryFolder.root.listFiles().orEmpty().isEmpty())
    }

    @Test
    fun sparseSheetKeepsColumnNumbersWhenSomeRowsOmitTheDate() {
        val bytes = officeArchive {
            part("xl/worksheets/sheet1.xml", """<worksheet><sheetData>
                <row><c r="A1"><v>日期</v></c><c r="C1"><v>项目</v></c><c r="XFD1"><v>支出</v></c></row>
                <row><c r="A2"><v>2026-03-01</v></c><c r="C2"><v>苹果</v></c><c r="XFD2"><v>2.50</v></c></row>
                <row><c r="C3"><v>早餐</v></c><c r="XFD3"><v>5.20</v></c></row>
            </sheetData></worksheet>""")
        }
        val preview = BillImportManager.readStream(bytes.inputStream(), "账单.xlsx", temporaryFolder.root)
        assertEquals(listOf("苹果", "早餐"), preview.entries.map { it.title })
        assertEquals(listOf(250L, 520L), preview.entries.map { it.amountCents })
    }

    @Test
    fun importsThousandsOfWorksheetRowsAndReportsActualWorksheetRowNumbers() {
        val shared = "<sst><si><t>日期</t></si><si><t>项目</t></si><si><t>收入</t></si><si><t>工资</t></si></sst>"
        val header = """<row r="1"><c r="A1" t="s"><v>0</v></c><c r="B1" t="s"><v>1</v></c><c r="C1" t="s"><v>2</v></c></row>"""
        fun row(number: Int, date: String) = """<row r="$number"><c r="A$number" t="inlineStr"><is><t>$date</t></is></c><c r="B$number" t="s"><v>3</v></c><c r="C$number"><v>1.25</v></c></row>"""
        fun workbook(data: String) = officeArchive {
            part("xl/worksheets/sheet1.xml", "<worksheet><sheetData>$header$data</sheetData></worksheet>")
            part("xl/sharedStrings.xml", shared)
            part("xl/worksheets/sheet2.xml", "unused")
        }
        val bytes = workbook((2..2_001).joinToString("") { row(it, "2026-03-01 12:30") })
        val large = BillImportManager.readStream(bytes.inputStream(), "账单.xlsx", temporaryFolder.root)
        assertEquals(2_000, large.entries.size)
        assertEquals(250_000L, large.entries.sumOf { it.amountCents })
        assertTrue(large.entries.all { it.type == EntryType.INCOME && it.title == "工资" })
        val invalid = workbook(row(12, "2026-02-30"))
        val failure = assertThrows(IllegalStateException::class.java) {
            BillImportManager.readStream(invalid.inputStream(), "账单.xlsx", temporaryFolder.root)
        }
        assertTrue(failure.message.orEmpty().contains("第 12 行"))
    }

    @Test
    fun parsesMarkdownDatesIncomeAndExpressions() {
        val text = """
            **7月1日（周三）**

            收入：昨日体育彩票+19.5

            - 键盘膜 9.87
            - 雪糕 5.4
            - 两个小西瓜 4
            - 体育彩票 30

            **7月2日（周四）**

            - 老乡鸡 21.04
            - 话费100
            - chatgpt中转站api 20
            - 螺蛳粉 13.8+12.8=26.6
            - 甜啦啦 6.2
        """.trimIndent()

        val preview = BillImportManager.parseText(text)

        assertEquals(10, preview.entries.size)
        assertEquals(19_50L, preview.entries.filter { it.type == EntryType.INCOME }.sumOf { it.amountCents })
        assertEquals(223_11L, preview.entries.filter { it.type == EntryType.EXPENSE }.sumOf { it.amountCents })
        assertEquals(26_60L, preview.entries.first { it.title == "螺蛳粉" }.amountCents)
        val apiExpense = preview.entries.first { "chatgpt" in it.title }
        assertTrue(apiExpense.category.startsWith("multi:subscriptions:"))
        assertEquals(listOf(apiExpense.category), apiExpense.multiLevelCategories)
        assertEquals("lottery", preview.entries.first { it.type == EntryType.INCOME }.incomeSource)
        val days = preview.entries.map {
            Instant.ofEpochMilli(it.timestamp).atZone(ZoneId.systemDefault()).dayOfMonth
        }.toSet()
        assertEquals(setOf(1, 2), days)
        assertTrue(preview.ignoredLines >= 0)
        assertEquals(false, preview.requiresDate)
    }

    @Test
    fun filtersTotalsAndRecognizesPlusIncomeAndTutoring() {
        val text = """
            收入：
            庄同学家教+160
            - 话费 100
            当日结余：+60
            当日合计：-20
            支出：
        """.trimIndent()

        val preview = BillImportManager.parseText(text)

        assertEquals(2, preview.entries.size)
        assertEquals(EntryType.INCOME, preview.entries.first { it.title.contains("庄同学") }.type)
        assertEquals("tutoring", preview.entries.first { it.type == EntryType.INCOME }.incomeSource)
        assertEquals(EntryType.EXPENSE, preview.entries.first { it.title == "话费" }.type)
        assertTrue(preview.requiresDate)
    }

    @Test
    fun importsCombinedMarkdownIncomeDetailsWithoutDailyTotal() {
        val preview = BillImportManager.parseText(
            """
                **2月1日 (周日)**
                **收入：+232.00 (卖书 60/周瑞帮忙付梯子费 12/庄同学家教 160)**
                **支出：**
                - 淡奶油 30.9
                **当日合计：+201.10**
            """.trimIndent(),
            "账单.md"
        )

        assertEquals(4, preview.entries.size)
        assertEquals(232_00L, preview.entries.filter { it.type == EntryType.INCOME }.sumOf { it.amountCents })
        assertEquals(30_90L, preview.entries.filter { it.type == EntryType.EXPENSE }.sumOf { it.amountCents })
        assertTrue(preview.entries.none { "合计" in it.title })
    }

    @Test
    fun yearlessFutureDateIsResolvedToPreviousYearAndFlaggedForConfirmation() {
        val preview = BillImportManager.parseText(
            "12月1日\n食堂晚餐 10.9",
            today = LocalDate.of(2026, 8, 1)
        )

        val importedDate = Instant.ofEpochMilli(preview.entries.single().timestamp)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        assertEquals(LocalDate.of(2025, 12, 1), importedDate)
        assertEquals(listOf(LocalDate.of(2025, 12, 1)), preview.inferredPreviousYearDates)
    }

    @Test
    fun explicitFutureYearRemainsExplicitAndDoesNotNeedPreviousYearConfirmation() {
        val preview = BillImportManager.parseText(
            "2027年12月1日\n考试报名 100",
            today = LocalDate.of(2026, 8, 1)
        )

        val importedDate = Instant.ofEpochMilli(preview.entries.single().timestamp)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        assertEquals(LocalDate.of(2027, 12, 1), importedDate)
        assertTrue(preview.inferredPreviousYearDates.isEmpty())
    }
}

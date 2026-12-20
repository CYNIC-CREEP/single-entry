package icu.freefeng.singleentry.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import org.xml.sax.Attributes
import org.xml.sax.ext.DefaultHandler2
import java.io.File
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.math.BigDecimal
import java.math.RoundingMode
import java.nio.charset.Charset
import java.nio.charset.CharacterCodingException
import java.time.DateTimeException
import java.time.LocalDate
import java.time.MonthDay
import java.time.ZoneId
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import javax.xml.parsers.SAXParserFactory

data class BillImportPreview(
    val entries: List<LedgerEntry>,
    val sourceName: String,
    val ignoredLines: Int,
    val requiresDate: Boolean = false,
    val inferredPreviousYearDates: List<LocalDate> = emptyList()
)

object BillImportManager {
    private const val MAX_FILE_BYTES = 20_000_000
    private const val MAX_XML_BYTES = 32_000_000
    private val datePattern = Regex("""(?<![\d.])(?:(\d{4})\s*[年/-]\s*)?(\d{1,2})\s*([月/-])\s*(\d{1,2})(?!\d)(?:\s*日)?""")
    private val ambiguousDate = Regex("""^\d{1,2}[-/]\d{1,2}[-/]\d{2,4}(?!\d)""")
    private val dateSuffix = Regex("""(?:[T ]?\d{1,2}:\d{2}(?::\d{2}(?:\.\d+)?)?(?:Z|[+-]\d{2}:?\d{2})?|[（(]?(?:星期|周)[一二三四五六日天][)）]?)?""")
    private val worksheetPath = Regex("""xl/worksheets/sheet\d+\.xml""")
    private val expenseHeaders = setOf("支出", "消费", "支出金额", "消费金额", "实付", "实付金额", "付款金额", "expense")
    private val incomeHeaders = setOf("收入", "入账", "收入金额", "入账金额", "收款金额", "income")
    private val amountHeaders = expenseHeaders + incomeHeaders + setOf("金额", "收支", "amount")
    private val titleHeaders = listOf("项目", "明细", "名称", "账单名", "title", "商品", "备注")
    private val directionHeaders = setOf("收支类型", "收支方向", "收支", "收入/支出", "支出/收入", "收/支")
    // XLSX stores sparse rows. Keep real column numbers without allocating all the
    // empty cells between the first column and e.g. XFD (column 16,384).
    private data class InputRow(val number: Int, val cells: List<String>, val columns: IntArray? = null) {
        fun columnAt(index: Int) = columns?.getOrNull(index) ?: index
        fun valueAt(column: Int): String {
            if (column < 0) return ""
            return cells.getOrNull(columns?.indexOf(column) ?: column).orEmpty()
        }
    }
    private val amountAtEnd = Regex("([+＋-]?\\d+(?:\\.\\d+)?(?:\\s*[+＋*/×-]\\s*\\d+(?:\\.\\d+)?)*(?:\\s*=\\s*[+＋-]?\\d+(?:\\.\\d+)?)?)\\s*(?:元)?$")

    fun readFile(context: Context, uri: Uri, allowMultiple: Boolean = true): BillImportPreview {
        val name = queryName(context, uri)
        return context.contentResolver.openInputStream(uri)?.use { input ->
            readStream(input, name, context.cacheDir, allowMultiple = allowMultiple)
        } ?: error("无法读取选择的文件")
    }

    internal fun readStream(
        input: InputStream,
        name: String,
        cacheDir: File,
        today: LocalDate = LocalDate.now(),
        allowMultiple: Boolean = true,
    ): BillImportPreview {
        val extension = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        // A bounded private spool also lets text files retry GB18030 without retaining two decodings.
        val file = File.createTempFile("bill-", ".tmp", cacheDir)
        val rows = try {
            file.outputStream().use { copyBill(input, it) }
            when (extension) {
                "xlsx" -> ZipFile(file).use(::readXlsx)
                "docx" -> ZipFile(file).use(::readDocx)
                else -> try {
                    file.inputStream().use { stream ->
                        InputStreamReader(stream, Charsets.UTF_8.newDecoder()).useLines { textRows(it, name) }
                    }
                } catch (_: CharacterCodingException) {
                    file.useLines(Charset.forName("GB18030")) { textRows(it, name) }
                }
            }
        } finally {
            file.delete()
        }
        return parseRows(rows, name, today).withTagPreference(allowMultiple)
    }

    private fun copyBill(input: InputStream, target: OutputStream) {
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var remaining = MAX_FILE_BYTES
        while (true) {
            val read = input.read(buffer, 0, minOf(buffer.size, remaining + 1))
            if (read < 0) return
            check(read <= remaining) { "文件过大，请选择 20MB 以内的账单" }
            target.write(buffer, 0, read)
            remaining -= read
        }
    }

    fun parseText(
        text: String,
        sourceName: String = "粘贴板",
        today: LocalDate = LocalDate.now(),
        allowMultiple: Boolean = true,
    ): BillImportPreview = parseRows(textRows(text.lineSequence(), sourceName), sourceName, today)
        .withTagPreference(allowMultiple)

    private fun textRows(lines: Sequence<String>, sourceName: String): List<InputRow> {
        val iterator = lines.iterator()
        if (!iterator.hasNext()) return emptyList()
        val first = iterator.next().removePrefix("\uFEFF")
        val all = sequence { yield(first); yieldAll(iterator) }
        if (first == ANALYSIS_MD_HEADER) {
            return all.mapIndexedNotNull { index, line ->
                if (line.isBlank() || line.startsWith("| --- |")) return@mapIndexedNotNull null
                val cells = line.removePrefix("|").removeSuffix("|").split('|', limit = 5)
                require(cells.size == 4) { "第 ${index + 1} 行的账单列数有误" }
                InputRow(index + 1, cells.map { cell ->
                    cell.trim().replace("<br>", "\n").replace("&lt;", "<").replace("&gt;", ">")
                        .replace("&#124;", "|").replace("&amp;", "&")
                })
            }.toList()
        }
        val delimiter = when (sourceName.substringAfterLast('.', "").lowercase(Locale.ROOT)) {
            "csv" -> ','
            "tsv" -> '\t'
            else -> when {
                first == ANALYSIS_TXT_HEADER -> '\t'
                first.startsWith("日期,账单名,收入金额,支出金额") -> ','
                else -> null
            }
        }
        if (delimiter != null) return delimitedRows(all, delimiter)
        return all.mapIndexedNotNull { index, line ->
            if (line.isBlank()) null
            else InputRow(index + 1, listOf(line))
        }.toList()
    }

    /** Pick once for the preview. Confirming or changing the import date uses that same selection. */
    private fun BillImportPreview.withTagPreference(allowMultiple: Boolean): BillImportPreview {
        if (allowMultiple) return this
        return copy(entries = entries.map { entry ->
            if (entry.type == EntryType.EXPENSE && entry.multiLevelCategories.size > 1) {
                entry.withExpenseTags(selectExpenseTags(entry.multiLevelCategories, allowMultiple = false))
            } else entry
        })
    }

    private fun parseRows(rows: List<InputRow>, sourceName: String, today: LocalDate): BillImportPreview {
        val cleaned = rows.filter { row -> row.cells.any { it.isNotBlank() } }
        val structured = parseStructuredTable(cleaned, today)
        if (structured.entries.isNotEmpty()) {
            return BillImportPreview(
                structured.entries,
                sourceName,
                (cleaned.size - structured.entries.size - 1).coerceAtLeast(0),
                requiresDate = !structured.hasDate,
                inferredPreviousYearDates = structured.inferredPreviousYearDates
            )
        }
        val result = parseLooseLines(cleaned, today)
        if (result.entries.isEmpty()) error("没有识别到可导入的账目，请确认每一行包含项目和金额")
        return BillImportPreview(
            result.entries,
            sourceName,
            result.ignored,
            requiresDate = !result.hasDate,
            inferredPreviousYearDates = result.inferredPreviousYearDates
        )
    }

    private data class ParseResult(
        val entries: List<LedgerEntry>,
        val ignored: Int,
        val hasDate: Boolean,
        val inferredPreviousYearDates: List<LocalDate>
    )
    private data class StructuredResult(
        val entries: List<LedgerEntry>,
        val hasDate: Boolean,
        val inferredPreviousYearDates: List<LocalDate> = emptyList()
    )
    private data class ResolvedDate(val date: LocalDate, val inferredPreviousYear: Boolean = false)

    /** An undated batch can use the date picker. A later date cannot date the earlier rows. */
    private class ImportDates(private val today: LocalDate) {
        private var current: LocalDate? = null
        private var firstUndatedRow: Int? = null
        private val inferred = sortedSetOf<LocalDate>()
        val hasDate get() = current != null
        val previousYears get() = inferred.toList()

        fun advance(resolved: ResolvedDate) {
            firstUndatedRow?.let { error("第 $it 行账目缺少日期，请先标注日期再重新识别。") }
            current = resolved.date
            if (resolved.inferredPreviousYear) inferred += resolved.date
        }

        fun forEntry(row: Int): LocalDate {
            current?.let { return it }
            if (firstUndatedRow == null) firstUndatedRow = row
            return today
        }
    }

    private val exportedDay = Regex("""(?:\*\*)?(\d{4})年(\d{1,2})月(\d{1,2})日 \([^)]+\)(?:\*\*)?""")
    private val exportedPayment = Regex("""(?:\*\*)?(收入|支出)：￥[+-]?(\d+\.\d{2})(?:\*\*)?\s+(.+)""")

    // Only the app's signed rows are records. Never read a date or amount out of the
    // summary, a quoted daily note, or a title such as "3月1日车票 2张".
    private fun exportedRows(lines: List<InputRow>): ParseResult? {
        val first = lines.firstOrNull()?.cells?.singleOrNull()?.trimStart('\uFEFF') ?: return null
        if (first.removePrefix("# ") != EXPORTED_BILL_TITLE) return null
        val details = lines.indexOfFirst { it.cells.singleOrNull()?.removePrefix("## ") == EXPORTED_DETAILS_TITLE }
        if (details < 0) return null
        var date: LocalDate? = null
        val entries = mutableListOf<LedgerEntry>()
        for (index in details + 1 until lines.size) {
            val row = lines[index]
            val line = row.cells.single()
            val day = exportedDay.matchEntire(line)
            if (day != null) {
                val (year, month, dayOfMonth) = day.destructured
                date = try {
                    LocalDate.of(year.toInt(), month.toInt(), dayOfMonth.toInt())
                } catch (_: DateTimeException) {
                    invalidDate(row.number, line)
                }
                continue
            }
            val (direction, amount, title) = exportedPayment.matchEntire(line)?.destructured ?: continue
            val cents = amount.toBigDecimalOrNull()?.toCents()?.takeIf { it > 0 } ?: continue
            val type = if (direction == "收入") EntryType.INCOME else EntryType.EXPENSE
            entries += importedEntry(title.trim(), cents, type, date ?: invalidDate(row.number, line), index)
        }
        return ParseResult(entries, ignored = 0, hasDate = date != null, inferredPreviousYearDates = emptyList())
    }

    private fun parseLooseLines(lines: List<InputRow>, today: LocalDate): ParseResult {
        exportedRows(lines)?.let { return it }
        val entries = mutableListOf<LedgerEntry>()
        val dates = ImportDates(today)
        var ignored = 0
        lines.forEachIndexed { index, row ->
            val line = cleanMarkup(row.cells.filter(String::isNotBlank).joinToString(" "))
            if (line.isBlank()) return@forEachIndexed
            ambiguousDate.find(line)?.let { invalidDate(row.number, it.value) }
            val dateMatch = datePattern.find(line)?.takeUnless { match ->
                // In a trailing price expression, 20-3=17 and 24/2=12 are not dates.
                match.groupValues[1].isEmpty() && match.groupValues[3] != "月" &&
                    match.range.first > 0 && amountAtEnd.find(line)?.let { it.range.first <= match.range.first } == true
            }
            val lineWithoutDate = dateMatch?.let { line.removeRange(it.range).trim(' ', '：', ':', '-', '—') } ?: line
            if (dateMatch != null) {
                dates.advance(dateFrom(dateMatch, today, row.number))
                if (lineWithoutDate.isBlank() || lineWithoutDate.matches(Regex("^[（(]?(?:周|星期).{1,3}[)）]?$"))) {
                    return@forEachIndexed
                }
            }
            if (lineWithoutDate.matches(Regex("^(收入|支出|收款|入账)\\s*[:：]?$", RegexOption.IGNORE_CASE)) ||
                lineWithoutDate.contains(Regex("当日(结余|合计)|本日(结余|合计)|日合计|总计|合计金额|期末余额"))
            ) return@forEachIndexed
            val incomePrefix = lineWithoutDate.matches(Regex("^(收入|收款|入账).*", RegexOption.IGNORE_CASE))
            val body = lineWithoutDate.replaceFirst(Regex("^(收入|支出|收款|入账)\\s*[:：]?\\s*", RegexOption.IGNORE_CASE), "")
            if (incomePrefix && body.contains(Regex("[（(].+[)）]\\s*$"))) {
                val details = body.substringAfter('(', body.substringAfter('（', "")).substringBeforeLast(')').substringBeforeLast('）')
                val detailEntries = details.split('/', '／', '、').mapIndexedNotNull { detailIndex, rawDetail ->
                    val detail = rawDetail.trim()
                    val match = amountAtEnd.find(detail) ?: return@mapIndexedNotNull null
                    val cents = evaluateAmount(match.value) ?: return@mapIndexedNotNull null
                    val title = detail.removeRange(match.range).trim(' ', '+', '＋', '-', '—')
                    if (title.isBlank() || cents <= 0) return@mapIndexedNotNull null
                    importedEntry(title, cents, EntryType.INCOME, dates.forEntry(row.number), index * 7 + detailIndex)
                }
                if (detailEntries.isNotEmpty()) {
                    entries += detailEntries
                    return@forEachIndexed
                }
            }
            val amountMatch = amountAtEnd.find(body)
            if (amountMatch == null) {
                ignored++
                return@forEachIndexed
            }
            val amountText = amountMatch.value.trim().removeSuffix("元")
            val cents = evaluateAmount(amountText)
            val title = body.removeRange(amountMatch.range).trim(' ', '：', ':', '-', '—', '+', '＋')
                .replace(Regex("\\s+"), " ")
            if (title.isBlank() || cents == null || cents <= 0) {
                ignored++
                return@forEachIndexed
            }
            val type = if (incomePrefix || amountText.trim().startsWith('+') || amountText.trim().startsWith('＋')) EntryType.INCOME else EntryType.EXPENSE
            entries += importedEntry(title, cents, type, dates.forEntry(row.number), index)
        }
        return ParseResult(entries, ignored, dates.hasDate, dates.previousYears)
    }

    private fun importedEntry(title: String, cents: Long, type: EntryType, date: LocalDate, order: Int): LedgerEntry {
        val entry = LedgerEntry(
            title = title.take(80),
            amountCents = cents,
            type = type,
            category = if (type == EntryType.INCOME) "income" else multiExpenseGroupCategory("misc"),
            incomeSource = if (type == EntryType.INCOME) EntryClassifier.classifyIncome(title) else null,
            timestamp = date.atTime(12, 0, (order % 59)).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        )
        if (type != EntryType.EXPENSE) return entry
        val tags = matchingExpenseLeaves(entry.title).ifEmpty { listOf(classifyMultiExpense(entry.title) ?: entry.category) }
        return entry.withExpenseTags(tags)
    }

    private fun parseStructuredTable(rows: List<InputRow>, today: LocalDate): StructuredResult {
        val headerIndex = rows.indexOfFirst { row ->
            row.cells.size > 1 && row.cells.any { cell -> amountHeaders.any { cell.contains(it, ignoreCase = true) } } &&
                row.cells.any { cell -> titleHeaders.any { cell.contains(it, ignoreCase = true) } }
        }
        if (headerIndex < 0) return StructuredResult(emptyList(), false)
        val header = rows[headerIndex].cells.map { it.substringBefore('（').substringBefore('(').trim().lowercase() }
        fun column(matches: (String) -> Boolean) = rows[headerIndex].columnAt(header.indexOfFirst(matches))
        fun findColumn(vararg words: String) = column { cell -> words.any(cell::contains) }
        val dateColumn = findColumn("日期", "时间", "date")
        val titleColumn = findColumn("项目", "明细", "名称", "账单名", "title", "商品")
            .takeIf { it >= 0 } ?: findColumn("备注")
        // Match value columns independently. “消费时间” and “收入/支出” do not contain prices.
        val expenseColumn = column { it in expenseHeaders }
        val incomeColumn = column { it in incomeHeaders }
        val amountColumn = column { it !in expenseHeaders && it !in incomeHeaders && ("金额" in it || "amount" in it) }
            .takeIf { it >= 0 } ?: column { it == "收支" }
        val typeColumn = column { it in directionHeaders }.takeIf { it >= 0 } ?: findColumn("类型", "类别", "type")
        if (titleColumn < 0 || (amountColumn < 0 && expenseColumn < 0 && incomeColumn < 0)) return StructuredResult(emptyList(), false)
        val dates = ImportDates(today)
        val exported = header.take(4) == listOf("日期", "账单名", "收入金额", "支出金额")
        val entries = rows.asSequence().drop(headerIndex + 1).mapIndexedNotNull { index, row ->
            fun cell(column: Int) = row.valueAt(column).trim()
            val title = if (exported) cell(titleColumn) else cleanMarkup(cell(titleColumn)).trim()
            if (!exported && title.contains(Regex("当日(结余|合计)|日合计|总计|期末余额"))) return@mapIndexedNotNull null
            if (dateColumn >= 0) parseDate(cell(dateColumn), today, row.number)?.let(dates::advance)
            if (title.isBlank()) return@mapIndexedNotNull null
            fun amount(column: Int) = if (column < 0) null else
                evaluateAmount(cell(column).replace(",", ""))?.takeIf { it > 0 }
            val income = amount(incomeColumn)
            val expense = amount(expenseColumn)
            val cents = amount(amountColumn) ?: income ?: expense ?: return@mapIndexedNotNull null
            val typeText = cell(typeColumn)
            val type = if (income != null || typeText.contains("收入") || typeText.contains("income", true) ||
                typeText == "收" || typeText == "入账" || cell(amountColumn).startsWith("+")) {
                EntryType.INCOME
            } else EntryType.EXPENSE
            importedEntry(title, cents, type, dates.forEntry(row.number), index)
        }.toList()
        return StructuredResult(entries, dates.hasDate, dates.previousYears)
    }

    private fun cleanMarkup(value: String): String = value
        .replace("**", "")
        .replace("__", "")
        .trim()
        .replace(Regex("^(?:[-–—•·*]|\\d+[.)、])\\s*"), "")
        .trim()

    private fun invalidDate(row: Int, raw: String): Nothing =
        error("第 $row 行日期「${raw.take(32)}」无效，请更正后重新识别。")

    private fun dateFrom(match: MatchResult, today: LocalDate, row: Int): ResolvedDate {
        val explicitYear = match.groupValues[1].toIntOrNull()
        val month = match.groupValues[2].toInt()
        val day = match.groupValues[4].toInt()
        if (explicitYear == 0) invalidDate(row, match.value)
        return try {
            val previous = explicitYear == null && MonthDay.of(month, day) > MonthDay.from(today)
            val year = explicitYear ?: if (previous) today.year - 1 else today.year
            ResolvedDate(LocalDate.of(year, month, day), inferredPreviousYear = previous)
        } catch (_: DateTimeException) {
            invalidDate(row, match.value)
        }
    }

    private fun parseDate(text: String, today: LocalDate, row: Int): ResolvedDate? {
        val normalized = text.trim()
        if (normalized.isEmpty()) return null
        datePattern.find(normalized)?.let {
            if (it.range.first != 0 || !dateSuffix.matches(normalized.substring(it.range.last + 1).trim())) {
                invalidDate(row, normalized)
            }
            return dateFrom(it, today, row)
        }
        normalized.toDoubleOrNull()?.takeIf { it in 20_000.0..80_000.0 }?.let {
            return ResolvedDate(LocalDate.of(1899, 12, 30).plusDays(it.toLong()))
        }
        invalidDate(row, normalized)
    }

    private fun evaluateAmount(text: String): Long? {
        val normalized = text.replace(" ", "").replace("＋", "+").replace("×", "*")
            .replace("¥", "").replace("￥", "").removeSuffix("元")
        val resultText = normalized.substringAfterLast('=', normalized).trimStart('+', '-')
        resultText.toBigDecimalOrNull()?.let { return it.toCents() }
        val pieces = normalized.substringBefore('=').split('+')
        if (pieces.size > 1 && pieces.all { it.toBigDecimalOrNull() != null }) {
            return pieces.map { it.toBigDecimal() }.fold(BigDecimal.ZERO, BigDecimal::add).toCents()
        }
        return null
    }

    private fun BigDecimal.toCents(): Long? = runCatching {
        abs().multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP).longValueExact()
    }.getOrNull()

    private fun queryName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) return cursor.getString(0) ?: "账单文件"
        }
        return uri.lastPathSegment ?: "账单文件"
    }

    /** Stream quoted fields across physical lines, preserving the original row number for errors. */
    private fun delimitedRows(lines: Sequence<String>, delimiter: Char): List<InputRow> = buildList {
        var values = mutableListOf<String>()
        val current = StringBuilder()
        var quoted = false
        var row = 1
        var exported = false
        fun finishCell() {
            check(values.size < 16_384) { "账单列数过多，请只保留需要导入的列。" }
            val raw = current.toString()
            val literal = raw.removePrefix("'")
            values += if (exported && raw.startsWith("'") && CsvBillManager.needsLiteralPrefix(literal)) literal else raw
            current.clear()
        }
        for ((lineIndex, line) in lines.withIndex()) {
            if (quoted) current.append('\n') else {
                if (line.isBlank()) continue
                row = lineIndex + 1
            }
            var index = 0
            while (index < line.length) {
                val char = line[index]
                when {
                    char == '"' && quoted && line.getOrNull(index + 1) == '"' -> {
                        current.append('"')
                        index++
                    }
                    char == '"' && (quoted || current.isEmpty()) -> quoted = !quoted
                    char == delimiter && !quoted -> finishCell()
                    else -> current.append(char)
                }
                index++
            }
            if (!quoted) {
                finishCell()
                if (isEmpty()) exported = values.take(4) == listOf("日期", "账单名", "收入金额", "支出金额")
                add(InputRow(row, values))
                values = mutableListOf()
            }
        }
        check(!quoted) { "第 $row 行引号没有闭合，请检查原文件。" }
    }

    private fun readDocx(zip: ZipFile): List<InputRow> {
        val xml = zip.getEntry("word/document.xml") ?: error("不是有效的 Word 文档")
        val rows = mutableListOf<InputRow>()
        val handler = object : OfficeXmlHandler() {
            var hasTable = false
            var cells = mutableListOf<String>()
            var cell: StringBuilder? = null
            var paragraph: StringBuilder? = null
            var inText = false

            override fun startElement(uri: String, localName: String, qName: String, attributes: Attributes) {
                when (localName) {
                    "tr" -> {
                        // Table data takes precedence over unstructured paragraphs, as in the existing importer.
                        if (!hasTable) rows.clear()
                        hasTable = true
                        cells = mutableListOf()
                    }
                    "tc" -> cell = StringBuilder()
                    "p" -> if (!hasTable) paragraph = StringBuilder()
                    "t" -> inText = true
                }
            }

            override fun characters(chars: CharArray, start: Int, length: Int) {
                if (inText) (cell ?: paragraph)?.append(chars, start, length)
            }

            override fun endElement(uri: String, localName: String, qName: String) {
                when (localName) {
                    "t" -> inText = false
                    "tc" -> {
                        cells.add(cell.toString())
                        cell = null
                    }
                    "tr" -> rows.add(InputRow(rows.size + 1, cells))
                    "p" -> if (!hasTable) {
                        rows.add(InputRow(rows.size + 1, listOf(paragraph.toString())))
                        paragraph = null
                    }
                }
            }
        }
        readOfficeXml(zip, xml, handler, MAX_XML_BYTES)
        return rows
    }

    private fun readXlsx(zip: ZipFile): List<InputRow> {
        val sheet = zip.entries().asSequence().firstOrNull { worksheetPath.matches(it.name) }
            ?: error("Excel 中没有可读取的工作表")
        val shared = mutableListOf<String>()
        var remaining = MAX_XML_BYTES
        zip.getEntry("xl/sharedStrings.xml")?.let { strings ->
            val handler = object : OfficeXmlHandler() {
                val text = StringBuilder()
                var inText = false

                override fun startElement(uri: String, localName: String, qName: String, attributes: Attributes) {
                    when (localName) {
                        "si" -> text.clear()
                        "t" -> inText = true
                    }
                }

                override fun characters(chars: CharArray, start: Int, length: Int) {
                    if (inText) text.append(chars, start, length)
                }

                override fun endElement(uri: String, localName: String, qName: String) {
                    when (localName) {
                        "t" -> inText = false
                        "si" -> shared += text.toString()
                    }
                }
            }
            remaining = readOfficeXml(zip, strings, handler, remaining)
        }

        val rows = mutableListOf<InputRow>()
        val handler = object : OfficeXmlHandler() {
            var cells = mutableListOf<String>()
            val columns = mutableListOf<Int>()
            var rowNumber = 0
            var column = -1
            var sharedIndex = false
            var inValue = false
            // Shared string references can represent far more text than the ZIP entries contain.
            var remainingCharacters = MAX_XML_BYTES
            val text = StringBuilder()

            override fun startElement(uri: String, localName: String, qName: String, attributes: Attributes) {
                when (localName) {
                    "row" -> {
                        rowNumber = attributes.getValue("r")?.toIntOrNull() ?: (rowNumber + 1)
                        cells = mutableListOf()
                        columns.clear()
                        column = -1
                    }
                    "c" -> {
                        column = attributes.getValue("r")?.let(::columnIndex) ?: (column + 1)
                        require(column in 0 until 16_384) { "Excel 第 $rowNumber 行的列号无效。" }
                        sharedIndex = attributes.getValue("t") == "s"
                        text.clear()
                    }
                    "v", "t" -> inValue = true
                }
            }

            override fun characters(chars: CharArray, start: Int, length: Int) {
                if (inValue) text.append(chars, start, length)
            }

            override fun endElement(uri: String, localName: String, qName: String) {
                when (localName) {
                    "v", "t" -> inValue = false
                    "c" -> {
                        if (text.isEmpty()) return
                        val raw = text.toString()
                        val value = if (sharedIndex) {
                            shared.getOrNull(raw.toIntOrNull() ?: -1) ?: error("Excel 第 $rowNumber 行的共享文本无效。")
                        } else raw
                        remainingCharacters -= value.length
                        check(remainingCharacters >= 0) { "Excel 单元格文本过多，请拆分后导入。" }
                        columns += column
                        cells += value
                    }
                    "row" -> if (cells.isNotEmpty()) rows.add(InputRow(rowNumber, cells, columns.toIntArray()))
                }
            }
        }
        readOfficeXml(zip, sheet, handler, remaining)
        return rows
    }

    private fun columnIndex(reference: String): Int {
        val letters = reference.takeWhile(Char::isLetter).uppercase()
        require(letters.length in 1..3 && letters.all { it in 'A'..'Z' }) { "Excel 列号无效。" }
        return letters.fold(0) { total, char -> total * 26 + (char - 'A' + 1) } - 1
    }

    private abstract class OfficeXmlHandler : DefaultHandler2() {
        override fun startDTD(name: String?, publicId: String?, systemId: String?) {
            error("不支持包含外部文档定义的 Office 文件。")
        }
    }

    /** Check both the directory's size hint and the actual decoded bytes before building rows. */
    private fun readOfficeXml(zip: ZipFile, part: ZipEntry, handler: OfficeXmlHandler, budget: Int): Int {
        val message = "账单内容解压后超过 32MB，请拆分后导入。"
        check(part.size <= budget) { message }
        var remaining = budget
        zip.getInputStream(part).use { source ->
            val bounded = object : InputStream() {
                override fun read(): Int {
                    val byte = source.read()
                    if (byte >= 0) check(--remaining >= 0) { message }
                    return byte
                }

                override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                    val count = source.read(buffer, offset, minOf(length, remaining + 1))
                    if (count > 0) {
                        check(count <= remaining) { message }
                        remaining -= count
                    }
                    return count
                }
            }
            val parser = SAXParserFactory.newInstance().apply { isNamespaceAware = true }.newSAXParser()
            parser.setProperty("http://xml.org/sax/properties/lexical-handler", handler)
            parser.parse(bounded, handler)
        }
        return remaining
    }
}

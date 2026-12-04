package icu.freefeng.singleentry.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.math.BigDecimal
import java.math.RoundingMode
import java.nio.charset.Charset
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

data class BillImportPreview(
    val entries: List<LedgerEntry>,
    val sourceName: String,
    val ignoredLines: Int,
    val requiresDate: Boolean = false,
    val inferredPreviousYearDates: List<LocalDate> = emptyList()
)

object BillImportManager {
    private val datePattern = Regex("(?:(\\d{4})\\s*[年/-])?\\s*(\\d{1,2})\\s*[月/-]\\s*(\\d{1,2})\\s*日?")
    private val amountAtEnd = Regex("([+＋-]?\\d+(?:\\.\\d+)?(?:\\s*[+＋*/×-]\\s*\\d+(?:\\.\\d+)?)*(?:\\s*=\\s*[+＋-]?\\d+(?:\\.\\d+)?)?)\\s*(?:元)?$")

    fun readFile(context: Context, uri: Uri): BillImportPreview {
        val name = queryName(context, uri)
        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
            input.readBytes().also { if (it.size > 20_000_000) error("文件过大，请选择 20MB 以内的账单") }
        } ?: error("无法读取选择的文件")
        val rows = when (name.substringAfterLast('.', "").lowercase(Locale.ROOT)) {
            "xlsx" -> readXlsx(bytes)
            "docx" -> readDocx(bytes)
            "csv" -> decodeText(bytes).lineSequence().map { parseDelimited(it, ',') }.toList()
            "tsv" -> decodeText(bytes).lineSequence().map { parseDelimited(it, '\t') }.toList()
            else -> decodeText(bytes).lineSequence().map(::listOf).toList()
        }
        return parseRows(rows, name, LocalDate.now())
    }

    fun parseText(
        text: String,
        sourceName: String = "粘贴板",
        today: LocalDate = LocalDate.now()
    ): BillImportPreview = parseRows(text.lineSequence().map(::listOf).toList(), sourceName, today)

    private fun parseRows(rows: List<List<String>>, sourceName: String, today: LocalDate): BillImportPreview {
        val cleaned = rows.filter { row -> row.any { it.isNotBlank() } }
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
        val lines = cleaned.map { row -> row.filter { it.isNotBlank() }.joinToString(" ") }
        val result = parseLooseLines(lines, today)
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

    private fun parseLooseLines(lines: List<String>, today: LocalDate): ParseResult {
        val entries = mutableListOf<LedgerEntry>()
        val inferredPreviousYearDates = linkedSetOf<LocalDate>()
        var activeDate = today
        var ignored = 0
        var hasDate = false
        lines.forEachIndexed { index, raw ->
            val line = cleanMarkup(raw)
            if (line.isBlank()) return@forEachIndexed
            val dateMatch = datePattern.find(line)
            val lineWithoutDate = dateMatch?.let { line.removeRange(it.range).trim(' ', '：', ':', '-', '—') } ?: line
            if (dateMatch != null && (lineWithoutDate.isBlank() || lineWithoutDate.matches(Regex("^[（(]?(?:周|星期).{1,3}[)）]?$")))) {
                val resolved = dateFrom(dateMatch, today)
                activeDate = resolved.date
                if (resolved.inferredPreviousYear) inferredPreviousYearDates += resolved.date
                hasDate = true
                return@forEachIndexed
            }
            if (dateMatch != null) {
                val resolved = dateFrom(dateMatch, today)
                activeDate = resolved.date
                if (resolved.inferredPreviousYear) inferredPreviousYearDates += resolved.date
                hasDate = true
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
                    importedEntry(title, cents, EntryType.INCOME, activeDate, index * 7 + detailIndex)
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
            entries += importedEntry(title, cents, type, activeDate, index)
        }
        return ParseResult(entries, ignored, hasDate, inferredPreviousYearDates.sorted())
    }

    private fun importedEntry(title: String, cents: Long, type: EntryType, date: LocalDate, order: Int) = LedgerEntry(
        title = title.take(80),
        amountCents = cents,
        type = type,
        category = if (type == EntryType.INCOME) "income" else classifyMultiExpense(title) ?: multiExpenseGroupCategory("misc"),
        incomeSource = if (type == EntryType.INCOME) EntryClassifier.classifyIncome(title) else null,
        timestamp = date.atTime(12, 0, (order % 59)).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    ).withMultiExpenseTags()

    private fun parseStructuredTable(rows: List<List<String>>, today: LocalDate): StructuredResult {
        val headerIndex = rows.indexOfFirst { row ->
            val joined = row.joinToString(" ").lowercase()
            ("金额" in joined || "amount" in joined || "支出" in joined || "收入" in joined) &&
                ("项目" in joined || "明细" in joined || "名称" in joined || "title" in joined || "备注" in joined)
        }
        if (headerIndex < 0) return StructuredResult(emptyList(), false)
        val header = rows[headerIndex].map { it.trim().lowercase() }
        fun findColumn(vararg words: String) = header.indexOfFirst { cell -> words.any(cell::contains) }
        val dateColumn = findColumn("日期", "时间", "date")
        val titleColumn = findColumn("项目", "明细", "名称", "title", "备注", "商品")
        val amountColumn = findColumn("金额", "amount", "收支")
        val expenseColumn = findColumn("支出", "消费")
        val incomeColumn = findColumn("收入", "入账")
        val typeColumn = findColumn("类型", "类别", "收入/支出", "收支类型", "type")
        if (titleColumn < 0 || (amountColumn < 0 && expenseColumn < 0 && incomeColumn < 0)) return StructuredResult(emptyList(), false)
        var activeDate = today
        var hasDate = false
        val inferredPreviousYearDates = linkedSetOf<LocalDate>()
        val entries = rows.drop(headerIndex + 1).mapIndexedNotNull { index, row ->
            fun cell(column: Int) = row.getOrNull(column).orEmpty().trim()
            if (dateColumn >= 0) parseDate(cell(dateColumn), today)?.let { resolved ->
                activeDate = resolved.date
                if (resolved.inferredPreviousYear) inferredPreviousYearDates += resolved.date
                hasDate = true
            }
            val title = cleanMarkup(cell(titleColumn)).trim()
            if (title.contains(Regex("当日(结余|合计)|日合计|总计|期末余额"))) return@mapIndexedNotNull null
            val incomeAmount = if (incomeColumn >= 0) cell(incomeColumn) else ""
            val expenseAmount = if (expenseColumn >= 0) cell(expenseColumn) else ""
            val amountRaw = when {
                incomeAmount.isNotBlank() -> incomeAmount
                expenseAmount.isNotBlank() -> expenseAmount
                else -> cell(amountColumn)
            }.replace(",", "").replace("¥", "").replace("￥", "")
            val cents = evaluateAmount(amountRaw) ?: return@mapIndexedNotNull null
            if (title.isBlank() || cents <= 0) return@mapIndexedNotNull null
            val typeText = if (typeColumn >= 0) cell(typeColumn) else if (amountColumn >= 0) cell(amountColumn) else ""
            val type = if (incomeAmount.isNotBlank() || typeText.contains("收入") || typeText.contains("income", true) || amountRaw.trim().startsWith("+")) {
                EntryType.INCOME
            } else EntryType.EXPENSE
            importedEntry(title, cents, type, activeDate, index)
        }
        return StructuredResult(entries, hasDate, inferredPreviousYearDates.sorted())
    }

    private fun cleanMarkup(value: String): String = value
        .replace("**", "")
        .replace("__", "")
        .trim()
        .replace(Regex("^(?:[-–—•·*]|\\d+[.)、])\\s*"), "")
        .trim()

    private fun dateFrom(match: MatchResult, today: LocalDate): ResolvedDate {
        val explicitYear = match.groupValues[1].toIntOrNull()
        val year = explicitYear ?: today.year
        val month = match.groupValues[2].toInt()
        val day = match.groupValues[3].toInt()
        val candidate = runCatching { LocalDate.of(year, month, day) }.getOrElse { return ResolvedDate(today) }
        return if (explicitYear == null && candidate.isAfter(today)) {
            ResolvedDate(candidate.minusYears(1), inferredPreviousYear = true)
        } else {
            ResolvedDate(candidate)
        }
    }

    private fun parseDate(text: String, today: LocalDate): ResolvedDate? {
        val normalized = text.trim()
        datePattern.find(normalized)?.let { return dateFrom(it, today) }
        normalized.toDoubleOrNull()?.takeIf { it in 20_000.0..80_000.0 }?.let {
            return ResolvedDate(LocalDate.of(1899, 12, 30).plusDays(it.toLong()))
        }
        return runCatching { ResolvedDate(LocalDate.parse(normalized.take(10))) }.getOrNull()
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

    private fun decodeText(bytes: ByteArray): String {
        val utf8 = bytes.toString(Charsets.UTF_8)
        return if ('\uFFFD' in utf8) bytes.toString(Charset.forName("GB18030")) else utf8
    }

    private fun parseDelimited(line: String, delimiter: Char): List<String> {
        val values = mutableListOf<String>()
        val current = StringBuilder()
        var quoted = false
        var index = 0
        while (index < line.length) {
            val char = line[index]
            when {
                char == '"' && quoted && index + 1 < line.length && line[index + 1] == '"' -> {
                    current.append('"'); index++
                }
                char == '"' -> quoted = !quoted
                char == delimiter && !quoted -> { values += current.toString(); current.clear() }
                else -> current.append(char)
            }
            index++
        }
        values += current.toString()
        return values
    }

    private fun readDocx(bytes: ByteArray): List<List<String>> {
        val files = unzip(bytes)
        val xml = files["word/document.xml"] ?: error("不是有效的 Word 文档")
        val document = parseXml(xml)
        val tableRows = document.getElementsByTagNameNS("*", "tr")
        if (tableRows.length > 0) {
            return buildList {
                for (rowIndex in 0 until tableRows.length) {
                    val cells = (tableRows.item(rowIndex) as Element).getElementsByTagNameNS("*", "tc")
                    add(buildList {
                        for (cellIndex in 0 until cells.length) {
                            val texts = (cells.item(cellIndex) as Element).getElementsByTagNameNS("*", "t")
                            add(buildString { for (textIndex in 0 until texts.length) append(texts.item(textIndex).textContent) })
                        }
                    })
                }
            }
        }
        val paragraphs = document.getElementsByTagNameNS("*", "p")
        return buildList {
            for (index in 0 until paragraphs.length) {
                val paragraph = paragraphs.item(index) as Element
                val texts = paragraph.getElementsByTagNameNS("*", "t")
                val line = buildString { for (textIndex in 0 until texts.length) append(texts.item(textIndex).textContent) }
                if (line.isNotBlank()) add(listOf(line))
            }
        }
    }

    private fun readXlsx(bytes: ByteArray): List<List<String>> {
        val files = unzip(bytes)
        val sharedStrings = files["xl/sharedStrings.xml"]?.let { xml ->
            val document = parseXml(xml)
            val items = document.getElementsByTagNameNS("*", "si")
            buildList {
                for (index in 0 until items.length) {
                    val texts = (items.item(index) as Element).getElementsByTagNameNS("*", "t")
                    add(buildString { for (textIndex in 0 until texts.length) append(texts.item(textIndex).textContent) })
                }
            }
        }.orEmpty()
        val sheetXml = files.entries.firstOrNull { it.key.matches(Regex("xl/worksheets/sheet\\d+\\.xml")) }?.value
            ?: error("Excel 中没有可读取的工作表")
        val document = parseXml(sheetXml)
        val rowNodes = document.getElementsByTagNameNS("*", "row")
        return buildList {
            for (rowIndex in 0 until rowNodes.length) {
                val cells = (rowNodes.item(rowIndex) as Element).getElementsByTagNameNS("*", "c")
                val values = mutableListOf<String>()
                for (cellIndex in 0 until cells.length) {
                    val cell = cells.item(cellIndex) as Element
                    val column = columnIndex(cell.getAttribute("r"))
                    while (values.size <= column) values += ""
                    val type = cell.getAttribute("t")
                    val raw = cell.getElementsByTagNameNS("*", "v").item(0)?.textContent
                        ?: cell.getElementsByTagNameNS("*", "t").item(0)?.textContent.orEmpty()
                    values[column] = if (type == "s") sharedStrings.getOrNull(raw.toIntOrNull() ?: -1).orEmpty() else raw
                }
                add(values)
            }
        }
    }

    private fun columnIndex(reference: String): Int {
        val letters = reference.takeWhile(Char::isLetter).uppercase()
        return letters.fold(0) { total, char -> total * 26 + (char - 'A' + 1) } - 1
    }

    private fun unzip(bytes: ByteArray): Map<String, ByteArray> = buildMap {
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) put(entry.name, zip.readBytes())
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
    }

    private fun parseXml(bytes: ByteArray) = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = true
        setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        setFeature("http://xml.org/sax/features/external-general-entities", false)
        setFeature("http://xml.org/sax/features/external-parameter-entities", false)
    }.newDocumentBuilder().parse(ByteArrayInputStream(bytes))
}

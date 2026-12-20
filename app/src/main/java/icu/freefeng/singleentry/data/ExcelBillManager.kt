package icu.freefeng.singleentry.data

import java.io.ByteArrayOutputStream
import java.math.BigDecimal
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Writes a small, standards-compliant Office Open XML workbook without
 * bundling a heavyweight spreadsheet runtime into the Android app.
 */
object ExcelBillManager {
    internal fun fileName(month: String): String = YearMonth.parse(month).let {
        "${it.year}年${it.monthValue}月账单.xlsx"
    }

    internal fun buildWorkbook(entries: List<LedgerEntry>): ByteArray {
        val zone = ZoneId.systemDefault()
        val dates = entries.map { Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() }
        val end = requireNotNull(dates.maxOrNull())
        return buildWorkbook(billExportSnapshot(entries, BillExportRange(dates.min(), end), end, zone))
    }

    internal fun buildWorkbook(snapshot: BillExportSnapshot): ByteArray {
        val output = ByteArrayOutputStream()
        val summary = snapshot.options.includeSummary
        ZipOutputStream(output).use { zip ->
            zip.writeXml("[Content_Types].xml", contentTypesXml(summary))
            zip.writeXml("_rels/.rels", rootRelationshipsXml)
            zip.writeXml("xl/workbook.xml", workbookXml(summary))
            zip.writeXml("xl/_rels/workbook.xml.rels", workbookRelationshipsXml(summary))
            zip.writeXml("xl/styles.xml", stylesXml)
            // The import reader consumes the first worksheet only. Keep summaries separate.
            zip.writeXml("xl/worksheets/sheet1.xml", worksheetXml(snapshot))
            if (summary) zip.writeXml("xl/worksheets/sheet2.xml", summaryXml(snapshot))
        }
        return output.toByteArray()
    }

    private fun summaryXml(snapshot: BillExportSnapshot): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        append("""<cols><col min="1" max="1" width="19" customWidth="1"/><col min="2" max="2" width="32" customWidth="1"/></cols><sheetData>""")
        var row = 0
        fun entry(label: String, value: Any) {
            row++
            append("""<row r="$row">""")
            append(inlineStringCell("A", row, label, style = 1))
            when (value) {
                is Long -> append("""<c r="B$row" s="2" t="n"><v>${BigDecimal.valueOf(value, 2).toPlainString()}</v></c>""")
                is Int -> append("""<c r="B$row" t="n"><v>$value</v></c>""")
                else -> append(inlineStringCell("B", row, value.toString()))
            }
            append("</row>")
        }
        entry("账单范围", "${snapshot.range.start} 至 ${snapshot.range.end}")
        entry("自然日数", snapshot.calendarDays.toInt())
        entry("收入（元）", snapshot.incomeCents)
        entry("支出（元）", snapshot.expenseCents)
        entry("结余（元）", snapshot.balanceCents)
        entry("日均支出（元）", snapshot.dailyExpenseCents)
        entry("收入笔数", snapshot.incomeCount)
        entry("支出笔数", snapshot.expenseCount)
        if (snapshot.options.includeNotes) entry("每日备注条数", snapshot.noteCount)
        append("</sheetData></worksheet>")
    }

    private fun worksheetXml(snapshot: BillExportSnapshot): String {
        val table = BillExportTable(snapshot, excel = true)
        val columns = table.columns
        val ref = "A1:${columnName(columns.size)}${table.entries.size + 1}"
        return buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
            append("""<dimension ref="$ref"/>""")
            append("""<sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>""")
            append("""<sheetFormatPr defaultRowHeight="20"/>""")
            append("<cols>")
            columns.forEachIndexed { index, column ->
                val col = index + 1
                append("""<col min="$col" max="$col" width="${column.width}" customWidth="1"/>""")
            }
            append("</cols><sheetData>")
            append("""<row r="1" ht="24" customHeight="1">""")
            columns.forEachIndexed { index, column ->
                append(inlineStringCell(columnName(index + 1), 1, column.header, style = 1))
            }
            append("</row>")
            table.entries.forEachIndexed { index, entry ->
                val row = index + 2
                append("""<row r="$row">""")
                table.row(entry).forEachIndexed { position, value ->
                    val column = columnName(position + 1)
                    if (columns[position].monetary) {
                        if (value.isNotEmpty()) append("""<c r="$column$row" s="2" t="n"><v>$value</v></c>""")
                    } else append(inlineStringCell(column, row, value))
                }
                append("</row>")
            }
            append("</sheetData>")
            append("""<autoFilter ref="$ref"/>""")
            append("</worksheet>")
        }
    }

    private fun inlineStringCell(column: String, row: Int, value: String, style: Int = 3): String =
        """<c r="$column$row" s="$style" t="inlineStr"><is><t xml:space="preserve">${escapeXml(value)}</t></is></c>"""

    private fun columnName(index: Int): String {
        var value = index
        return buildString {
            while (value > 0) {
                insert(0, ('A'.code + (value - 1) % 26).toChar())
                value = (value - 1) / 26
            }
        }
    }

    private fun escapeXml(value: String): String = buildString(value.length) {
        value.forEach { char ->
            when (char) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> if (char == '\t' || char == '\n' || char == '\r' || char.code >= 0x20) append(char)
            }
        }
    }

    private fun ZipOutputStream.writeXml(path: String, content: String) {
        putNextEntry(ZipEntry(path))
        write(content.toByteArray(Charsets.UTF_8))
        closeEntry()
    }

    private fun contentTypesXml(summary: Boolean) = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
          <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
          <Default Extension="xml" ContentType="application/xml"/>
          <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
          <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
          ${if (summary) "<Override PartName=\"/xl/worksheets/sheet2.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>" else ""}
          <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
        </Types>
    """.trimIndent()

    private val rootRelationshipsXml = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
        </Relationships>
    """.trimIndent()

    private fun workbookXml(summary: Boolean) = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
          <sheets>
            <sheet name="账单" sheetId="1" r:id="rId1"/>
            ${if (summary) "<sheet name=\"汇总\" sheetId=\"2\" r:id=\"rId3\"/>" else ""}
          </sheets>
        </workbook>
    """.trimIndent()

    private fun workbookRelationshipsXml(summary: Boolean) = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
          <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
          ${if (summary) "<Relationship Id=\"rId3\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet2.xml\"/>" else ""}
        </Relationships>
    """.trimIndent()

    private val stylesXml = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
          <numFmts count="1">
            <numFmt numFmtId="164" formatCode="#,##0.00;[Red]-#,##0.00"/>
          </numFmts>
          <fonts count="2">
            <font><sz val="11"/><name val="Aptos"/></font>
            <font><b/><color rgb="FF4B3832"/><sz val="11"/><name val="Aptos"/></font>
          </fonts>
          <fills count="3">
            <fill><patternFill patternType="none"/></fill>
            <fill><patternFill patternType="gray125"/></fill>
            <fill><patternFill patternType="solid"><fgColor rgb="FFF3E2D4"/><bgColor indexed="64"/></patternFill></fill>
          </fills>
          <borders count="1">
            <border><left/><right/><top/><bottom/><diagonal/></border>
          </borders>
          <cellStyleXfs count="1">
            <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
          </cellStyleXfs>
          <cellXfs count="4">
            <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
            <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1" applyAlignment="1"><alignment vertical="center"/></xf>
            <xf numFmtId="164" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>
            <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
          </cellXfs>
          <cellStyles count="1">
            <cellStyle name="Normal" xfId="0" builtinId="0"/>
          </cellStyles>
        </styleSheet>
    """.trimIndent()
}

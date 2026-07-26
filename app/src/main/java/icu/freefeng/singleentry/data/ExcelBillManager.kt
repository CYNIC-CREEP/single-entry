package icu.freefeng.singleentry.data

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Writes a small, standards-compliant Office Open XML workbook without
 * bundling a heavyweight spreadsheet runtime into the Android app.
 */
object ExcelBillManager {
    private const val MIME_TYPE =
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

    fun writeMonth(context: Context, entries: List<LedgerEntry>, month: String): ExportedDocument {
        val monthEntries = entries
            .filter { SimpleDateFormat("yyyy-MM", Locale.US).format(Date(it.timestamp)) == month }
            .sortedBy { it.timestamp }
        if (monthEntries.none { it.type == EntryType.EXPENSE || it.type == EntryType.INCOME }) {
            error("这个月没有可以导出的收支账目")
        }

        val fileName = fileName(month)
        val bytes = buildWorkbook(monthEntries)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            writeToMediaStore(context, fileName, bytes)
        } else {
            writeToLegacyDownload(context, fileName, bytes)
        }
    }

    internal fun fileName(month: String): String {
        val values = month.split('-')
        return if (values.size == 2) {
            "${values[0]}年${values[1].toIntOrNull() ?: values[1]}月账单.xlsx"
        } else {
            "$month 账单.xlsx"
        }
    }

    internal fun buildWorkbook(entries: List<LedgerEntry>): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            zip.writeXml("[Content_Types].xml", contentTypesXml)
            zip.writeXml("_rels/.rels", rootRelationshipsXml)
            zip.writeXml("xl/workbook.xml", workbookXml)
            zip.writeXml("xl/_rels/workbook.xml.rels", workbookRelationshipsXml)
            zip.writeXml("xl/styles.xml", stylesXml)
            zip.writeXml("xl/worksheets/sheet1.xml", worksheetXml(entries))
        }
        return output.toByteArray()
    }

    private fun worksheetXml(entries: List<LedgerEntry>): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA)
        val rowCount = entries.size + 1
        return buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
            append("""<dimension ref="A1:G$rowCount"/>""")
            append("""<sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>""")
            append("""<sheetFormatPr defaultRowHeight="20"/>""")
            append("<cols>")
            append("""<col min="1" max="1" width="19" customWidth="1"/>""")
            append("""<col min="2" max="2" width="10" customWidth="1"/>""")
            append("""<col min="3" max="3" width="28" customWidth="1"/>""")
            append("""<col min="4" max="4" width="14" customWidth="1"/>""")
            append("""<col min="5" max="5" width="14" customWidth="1"/>""")
            append("""<col min="6" max="6" width="24" customWidth="1"/>""")
            append("""<col min="7" max="7" width="32" customWidth="1"/>""")
            append("</cols>")
            append("<sheetData>")
            append("""<row r="1" ht="24" customHeight="1">""")
            listOf("日期", "类型", "项目", "金额（元）", "标记", "地点", "备注")
                .forEachIndexed { index, value ->
                    append(inlineStringCell(columnName(index + 1), 1, value, style = 1))
                }
            append("</row>")
            entries.forEachIndexed { index, entry ->
                val row = index + 2
                val typeLabel = when (entry.type) {
                    EntryType.EXPENSE -> "支出"
                    EntryType.INCOME -> "收入"
                    EntryType.NOTE -> "备注"
                }
                val signedAmount = when (entry.type) {
                    EntryType.EXPENSE -> -entry.amountCents / 100.0
                    EntryType.INCOME -> entry.amountCents / 100.0
                    EntryType.NOTE -> null
                }
                val marker = markerLabelOf(entry).orEmpty()
                append("""<row r="$row">""")
                append(inlineStringCell("A", row, dateFormat.format(Date(entry.timestamp))))
                append(inlineStringCell("B", row, typeLabel))
                append(inlineStringCell("C", row, entry.title))
                if (signedAmount != null) {
                    append(
                        """<c r="D$row" s="2" t="n"><v>""" +
                            String.format(Locale.US, "%.2f", signedAmount) +
                            "</v></c>"
                    )
                }
                append(inlineStringCell("E", row, marker))
                append(inlineStringCell("F", row, entry.placeName.orEmpty()))
                append(inlineStringCell("G", row, entry.note))
                append("</row>")
            }
            append("</sheetData>")
            append("""<autoFilter ref="A1:G$rowCount"/>""")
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

    private fun writeToMediaStore(context: Context, fileName: String, bytes: ByteArray): ExportedDocument {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, MIME_TYPE)
            put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/single entry")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: error("无法在 Download 中创建 Excel")
        try {
            resolver.openOutputStream(uri, "w")?.use { it.write(bytes) }
                ?: error("无法写入 Excel")
            resolver.update(
                uri,
                ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) },
                null,
                null
            )
        } catch (error: Throwable) {
            resolver.delete(uri, null, null)
            throw error
        }
        return ExportedDocument("Download/single entry/$fileName", uri, MIME_TYPE)
    }

    private fun writeToLegacyDownload(
        context: Context,
        fileName: String,
        bytes: ByteArray
    ): ExportedDocument {
        @Suppress("DEPRECATION")
        val directory = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "single entry"
        )
        if (!directory.exists() && !directory.mkdirs()) {
            error("无法创建 Download/single entry")
        }
        val file = File(directory, fileName)
        FileOutputStream(file).use { it.write(bytes) }
        return ExportedDocument(
            file.absolutePath,
            FileProvider.getUriForFile(context, "${context.packageName}.files", file),
            MIME_TYPE
        )
    }

    private val contentTypesXml = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
          <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
          <Default Extension="xml" ContentType="application/xml"/>
          <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
          <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
          <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
        </Types>
    """.trimIndent()

    private val rootRelationshipsXml = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
        </Relationships>
    """.trimIndent()

    private val workbookXml = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
          <sheets>
            <sheet name="账单" sheetId="1" r:id="rId1"/>
          </sheets>
        </workbook>
    """.trimIndent()

    private val workbookRelationshipsXml = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
          <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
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

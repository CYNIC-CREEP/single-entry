package icu.freefeng.singleentry.data

import java.io.OutputStream

internal object CsvBillManager {
    fun write(snapshot: BillExportSnapshot, output: OutputStream) {
        val writer = output.bufferedWriter(Charsets.UTF_8)
        writer.append('\uFEFF') // Let desktop spreadsheet apps detect Chinese UTF-8 automatically.
        appendRows(snapshot, writer)
        writer.flush()
    }

    internal fun buildContent(snapshot: BillExportSnapshot): String = buildString { appendRows(snapshot, this) }

    private fun appendRows(snapshot: BillExportSnapshot, output: Appendable) {
        val table = BillExportTable(snapshot)
        output.append(table.columns.joinToString(",") { it.header }).append("\r\n")
        for (entry in table.entries) {
            output.append(table.row(entry).joinToString(",") { escape(it) }).append("\r\n")
        }
    }

    internal fun escape(raw: String): String {
        // Quotes protect delimiters but do not stop a spreadsheet from evaluating a formula.
        val value = if (needsLiteralPrefix(raw)) "'$raw" else raw
        return if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' || it == '\t' }) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else value
    }

    internal fun needsLiteralPrefix(value: String): Boolean {
        if (value.startsWith('\t') || value.startsWith('\n') || value.startsWith('\r')) return true
        val first = value.firstOrNull { !it.isWhitespace() && it.category != CharCategory.FORMAT }
        return first != null && first in "=+-@＝＋－＠'"
    }
}

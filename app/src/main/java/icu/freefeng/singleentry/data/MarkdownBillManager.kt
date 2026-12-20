package icu.freefeng.singleentry.data

import java.math.BigDecimal
import java.time.Instant
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

object MarkdownBillManager {
    internal fun fileName(month: String): String = YearMonth.parse(month).let {
        "${it.year}年${it.monthValue}月账单.md"
    }

    internal fun buildMonthContent(entries: List<LedgerEntry>, month: String): String {
        val selected = YearMonth.parse(month)
        val range = BillExportRange(selected.atDay(1), selected.atEndOfMonth(), BillExportPeriod.MONTH)
        val snapshot = billExportSnapshot(entries, range, selected.atEndOfMonth())
        require(snapshot.transactionCount > 0) { "这个月没有可以导出的收支账目" }
        return textBill(snapshot, markdown = true, legacyMonth = true)
    }

    internal fun buildContent(snapshot: BillExportSnapshot): String = textBill(snapshot, markdown = true)
}

internal const val EXPORTED_BILL_TITLE = "single entry · 账单"
internal const val EXPORTED_DETAILS_TITLE = "每日明细"
internal const val ANALYSIS_MD_HEADER = "| 日期 | 账单名 | 收入金额 | 支出金额 |"
internal const val ANALYSIS_TXT_HEADER = "日期\t账单名\t收入金额\t支出金额"

private fun StringBuilder.appendAnalysisTable(snapshot: BillExportSnapshot, markdown: Boolean) {
    val table = BillExportTable(snapshot)
    if (markdown) {
        appendLine(ANALYSIS_MD_HEADER)
        appendLine("| --- | --- | ---: | ---: |")
    } else appendLine(ANALYSIS_TXT_HEADER)
    for (entry in table.entries) {
        val cells = table.row(entry)
        if (markdown) appendLine(cells.joinToString(" | ", prefix = "| ", postfix = " |") { cell ->
            cell.replace("&", "&amp;").replace("|", "&#124;").replace("<", "&lt;").replace(">", "&gt;")
                .lineSequence().joinToString("<br>")
        }) else appendLine(cells.joinToString("\t", transform = CsvBillManager::escape))
    }
}

/** Format row fields directly so a literal Markdown character in a title survives TXT export. */
internal fun textBill(snapshot: BillExportSnapshot, markdown: Boolean, legacyMonth: Boolean = false): String = buildString {
    val options = snapshot.options
    if (!options.includeTags && !options.includeTime && !options.includePlaces && !options.includeNotes && !options.includeSummary) {
        appendAnalysisTable(snapshot, markdown)
        return@buildString
    }
    val emphasis = if (markdown) "**" else ""
    val quote = if (markdown) "> " else "备注："
    val date = DateTimeFormatter.ofPattern(if (legacyMonth) "M月d日 (EEE)" else "uuuu年M月d日 (EEE)", Locale.CHINA)
    fun amount(cents: Long) = BigDecimal.valueOf(cents, 2).toPlainString()
    fun signed(cents: Long) = "￥" + (if (cents > 0) "+" else "") + amount(cents)
    if (!legacyMonth) {
        appendLine((if (markdown) "# " else "") + EXPORTED_BILL_TITLE)
        appendLine()
        if (options.includeSummary) {
            appendLine("${snapshot.range.start} 至 ${snapshot.range.end} · ${snapshot.calendarDays} 个自然日")
            appendLine()
            appendLine("收入 ￥${amount(snapshot.incomeCents)}（${snapshot.incomeCount} 笔） · 支出 ￥${amount(snapshot.expenseCents)}（${snapshot.expenseCount} 笔）")
            if (markdown) appendLine()
            append("结余 ${signed(snapshot.balanceCents)} · 日均支出 ￥${amount(snapshot.dailyExpenseCents)}")
            if (options.includeNotes) append(" · 每日备注 ${snapshot.noteCount} 条")
            appendLine()
            appendLine()
        }
        appendLine((if (markdown) "## " else "") + EXPORTED_DETAILS_TITLE)
        appendLine()
    }
    for ((day, rows) in snapshot.byDay) {
        val transactions = rows.filter { it.type != EntryType.NOTE }
        if ((legacyMonth || !options.includeNotes) && transactions.isEmpty()) continue
        appendLine("$emphasis${day.format(date)}$emphasis")
        if (markdown) appendLine()
        var balance = 0L
        for (entry in transactions) {
            val income = entry.type == EntryType.INCOME
            val cents = if (income) entry.amountCents else -entry.amountCents
            val label = if (income) "收入" else "支出"
            val title = entry.title.lineSequence().joinToString(" ")
            when {
                legacyMonth && income -> appendLine("**收入：${signed(cents)} ($title ${amount(cents)})**")
                legacyMonth -> appendLine("- $title ${amount(entry.amountCents)}")
                else -> appendLine("$emphasis$label：${signed(cents)}$emphasis  $title")
            }
            if (!legacyMonth) {
                val metadata = buildList {
                    if (options.includeTime) add(Instant.ofEpochMilli(entry.timestamp).atZone(snapshot.zone).format(exportClock))
                    if (options.includeTags) markerLabelOf(entry)?.takeIf(String::isNotBlank)?.let { add("标签 · $it") }
                    if (options.includePlaces) entry.exportLocation().takeIf(String::isNotBlank)?.let { add("地点 · $it") }
                }
                if (metadata.isNotEmpty()) appendLine("  " + metadata.joinToString("   ").lineSequence().joinToString(" "))
                if (options.includeNotes && entry.note.isNotBlank()) {
                    entry.note.lineSequence().forEach { appendLine(quote + it) }
                }
            }
            if (markdown) appendLine()
            balance += cents
        }
        if (options.includeSummary && transactions.isNotEmpty()) {
            appendLine("${emphasis}当日合计：${signed(balance)}$emphasis")
            if (markdown) appendLine()
        }
        for (entry in rows) if (options.includeNotes && entry.type == EntryType.NOTE) {
            val prefix = if (legacyMonth) quote else if (markdown) "> 每日备注 · " else "每日备注："
            entry.exportNote().lineSequence().forEach { appendLine(prefix + it) }
            if (markdown) appendLine()
        }
        if (!markdown) appendLine()
    }
}

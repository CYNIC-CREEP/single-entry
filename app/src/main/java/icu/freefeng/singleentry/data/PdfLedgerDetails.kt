package icu.freefeng.singleentry.data

import android.graphics.Canvas
import android.graphics.Paint
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor

private data class LedgerGrid(
    val top: Float, val bottom: Float, val padding: Float, val step: Float, val project: Float, val tags: Float,
    val ink: String, val muted: String, val accent: String, val line: String, val header: String
)

private fun ledgerGrid(style: PdfStyle) = when (style) {
    PdfStyle.CITRUS -> LedgerGrid(142f, 768f, 8f, 20f, 133f, 302f, "292820", "746D63", "BE4820", "E0D8CB", "F5EBDD")
    PdfStyle.BLUE -> LedgerGrid(111f, 760f, 3.5f, 16f, 122f, 294f, "162840", "546883", "1B4DC8", "CEDBEA", "162840")
    PdfStyle.NOTEBOOK -> LedgerGrid(141f, 774f, 6f, 21f, 133f, 302f, "183C31", "536859", "286049", "BDCFBE", "DEEBDE")
}

internal data class PdfLedgerDay(
    val date: LocalDate, val slice: PdfDaySlice, val height: Float, val totals: List<Long>
)

internal data class PdfLedgerPage(val days: List<PdfLedgerDay>, val scale: Float, val note: String? = null) {
    private val amounts = days.flatMap { day -> day.slice.lines.mapNotNull { it.cents } }
    val count = amounts.size
    val income = amounts.filter { it > 0 }.sum()
    val expense = -amounts.filter { it < 0 }.sum()
}

/** A page subtotal counts only the amounts printed on it. A split day shows its total once. */
internal fun pdfLedgerPages(
    snapshot: BillExportSnapshot, firstOnly: Boolean = false, wrap: (String, PdfField) -> List<String>
): List<PdfLedgerPage> {
    val grid = ledgerGrid(snapshot.pdfStyle)
    val height = grid.bottom - grid.top
    val lineRatio = grid.step / PdfLineKind.ITEM.height
    val capacity = floor((height - grid.padding * 2) / lineRatio).toInt()
    val output = mutableListOf<PdfLedgerPage>()
    var days = mutableListOf<PdfLedgerDay>()
    var used = 0f
    fun flush(last: Boolean = false) {
        if (days.isEmpty()) return
        val maxSpacing = if (snapshot.pdfStyle == PdfStyle.CITRUS) 1.25f else 1.10f
        val note = if (last && snapshot.pdfStyle == PdfStyle.BLUE) pdfClosingNote(snapshot) else null
        // Keep page breaks and all row text sizes. The last table needs at most 46 pt less spacing.
        val available = if (note != null) height - 46f else height
        output += PdfLedgerPage(days, (available / used).coerceAtMost(maxSpacing), note)
        days = mutableListOf()
        used = 0f
    }
    for ((date, rows) in snapshot.byDay) {
        val records = rows.filter { it.type != EntryType.NOTE }
        val blocks = (records + rows.filter { it.type == EntryType.NOTE }).map {
            pdfEntryLines(it, snapshot.options, snapshot.zone, wrap)
        }.filter { it.isNotEmpty() }
        val daily = if (!snapshot.options.includeSummary) emptyList() else listOf(
            records.filter { it.type == EntryType.INCOME }.sumOf { it.amountCents },
            -records.filter { it.type == EntryType.EXPENSE }.sumOf { it.amountCents }
        ).filter { it != 0L }
        for (slice in pdfDaySlices(blocks, daily.size, capacity)) {
            val needed = slice.height * lineRatio + 2 * grid.padding
            // Keep the date together if it would otherwise leave a large gap in the monthly edition.
            // Reduce whitespace only, never font size. At 90% a normal row still has 18 pt of height.
            val fitsTightly = snapshot.pdfStyle == PdfStyle.CITRUS && used < height * .88f &&
                (used + needed) * .90f <= height
            if (slice.continuation || used + needed > height && !fitsTightly) {
                flush()
                if (firstOnly && output.isNotEmpty()) return output
            }
            days += PdfLedgerDay(date, slice, needed, daily)
            used += needed
        }
    }
    flush(last = true)
    return output
}

internal fun drawLedgerDetails(snapshot: BillExportSnapshot, fonts: PdfFonts, newPage: () -> Canvas) {
    val table = LedgerTable(snapshot, fonts)
    pdfLedgerPages(snapshot, wrap = table::wrap).forEach { table.draw(PdfInk(newPage(), fonts), it) }
}

internal fun drawLedgerPreview(canvas: Canvas, snapshot: BillExportSnapshot, fonts: PdfFonts) {
    val table = LedgerTable(snapshot, fonts)
    val page = pdfLedgerPages(snapshot, firstOnly = true, wrap = table::wrap).firstOrNull() ?: return
    table.draw(PdfInk(canvas, fonts), page)
}

private class LedgerTable(private val snapshot: BillExportSnapshot, private val fonts: PdfFonts) {
    private val grid = ledgerGrid(snapshot.pdfStyle)
    private val blue = snapshot.pdfStyle == PdfStyle.BLUE
    private val green = snapshot.pdfStyle == PdfStyle.NOTEBOOK
    private val options = snapshot.options
    private val sums = options.includeSummary
    private val mixed = snapshot.incomeCount > 0 && snapshot.expenseCount > 0
    private val amountLabel = if (mixed) "收支" else if (snapshot.expenseCount > 0) "支出" else "收入"
    private val crossYear = snapshot.range.start.year != snapshot.range.end.year
    private val project = grid.project + if (options.includeTime) 35f else 0f
    private val ink = pdfColor(grid.ink)
    private val muted = pdfColor(grid.muted)
    private val accent = pdfColor(grid.accent)
    private val rule = pdfColor(grid.line)
    private val heading = if (blue) pdfColor("FFFFFF") else if (green) ink else muted
    private val body = if (green) fonts.hand else fonts.sans
    private val small = if (green) fonts.marker else fonts.sans
    private val titleSize = if (blue) 9.5f else if (green) 11.5f else 10.4f
    private val tagSize = if (blue) 8.6f else 9.2f
    private val noteSize = if (blue) 8.2f else 8.6f
    private val datePattern = DateTimeFormatter.ofPattern(if (blue) "MM/dd" else "MM.dd", Locale.ROOT)
    private val right = Paint.Align.RIGHT
    private val widths = mapOf(
        PdfField.TITLE to (if (options.includeTags) grid.tags - 10f else 357f) - project,
        PdfField.TAG to (357f - grid.tags),
        PdfField.PLACE to (447f - project - 30f),
        PdfField.NOTE to (447f - project - 30f)
    )
    private val paints = PdfField.entries.associateWith { field ->
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = if (field == PdfField.TITLE) body else small
            textSize = when (field) {
                PdfField.TITLE -> titleSize
                PdfField.TAG -> tagSize
                else -> noteSize
            }
        }
    }

    fun wrap(value: String, field: PdfField) = pdfWrap(value) { line, start ->
        paints.getValue(field).breakText(line, start, minOf(line.length, start + 1024), true, widths.getValue(field), null)
    }

    private fun amount(cents: Long): String {
        val sign = if (!sums || !mixed) "" else if (cents > 0L) "+" else "−"
        return sign + pdfAmount(abs(cents))
    }

    private fun pageTitle(start: LocalDate, end: LocalDate): String {
        if (start.year != end.year) return "$start 至 $end"
        if (blue && start.month == end.month) {
            val month = start.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)).uppercase(Locale.ROOT)
            val days = if (start == end) "%02d".format(Locale.ROOT, start.dayOfMonth)
                else "%02d – %02d".format(Locale.ROOT, start.dayOfMonth, end.dayOfMonth)
            return "$month    /    $days"
        }
        val first = "${start.monthValue} 月 ${start.dayOfMonth} 日"
        return when {
            start == end -> first
            start.month == end.month -> "$first 至 ${end.dayOfMonth} 日"
            else -> "$first 至 ${end.monthValue} 月 ${end.dayOfMonth} 日"
        }
    }

    private fun header(p: PdfInk, page: PdfLedgerPage) = with(p) {
        val period = pageTitle(page.days.first().date, page.days.last().date)
        if (blue) {
            box(36f, 31f, 5f, 34f, accent)
            text("交易明细", 53f, 48f, 18f, ink, fonts.bold)
            text(period, 559f, 47f, 10f, accent, fonts.bold, right, 325f)
        } else {
            text("single entry", 36f, 37f, 13f, ink, fonts.serif)
            text(snapshot.range.label + if (green) "    /    每日手账" else "    /    每日账本",
                559f, 37f, 9.5f, muted, small, right, 350f)
            line(36f, 55f, 559f, 55f, if (green) rule else ink)
            text(period, 36f, 87f, if (green) 19f else 21f, ink, if (green) body else fonts.bold, maxWidth = 267f)
            if (sums && page.count > 0) {
                val summary = listOfNotNull("${page.count} 笔",
                    "收入 ${pdfAmount(page.income)} 元".takeIf { page.income > 0 },
                    "支出 ${pdfAmount(page.expense)} 元".takeIf { page.expense > 0 }).joinToString("   ·   ")
                text(summary, 559f, 90f, 10.3f, muted, small, right, 245f)
            }
        }
        val h = if (blue) 28f else if (green) 27f else 22f
        box(36f, grid.top - h, 523f, h, pdfColor(grid.header), if (blue) 0f else if (green) 6f else 3f)
        fun field(value: String, x: Float, align: Paint.Align = Paint.Align.LEFT) {
            text(value, x, grid.top - h / 2f, if (green) 10f else 8.7f, heading, if (green) small else fonts.bold, align)
        }
        field("日期", 46f)
        if (options.includeTime) field("时间", grid.project)
        field(if (sums) "项目" else "账单名", project)
        if (options.includeTags) field("标签", grid.tags)
        field(if (sums) "$amountLabel / 元" else "收入金额", 447f, right)
        field(if (!sums) "支出金额" else if (mixed) "当日收支 / 元" else "当日合计 / 元", 549f, right)
    }

    fun draw(p: PdfInk, page: PdfLedgerPage) = with(p) {
        header(p, page)
        var y = grid.top
        for ((index, day) in page.days.withIndex()) {
            val height = day.height * page.scale
            if (blue) {
                if (index % 2 == 0) box(36f, y, 523f, height, pdfColor("F2F6FD"))
                line(111f, y, 111f, y + height, pdfColor("DFE8F4"), .55f)
                if (sums) line(461f, y, 461f, y + height, pdfColor("DFE8F4"), .55f)
            }
            val center = y + height / 2f
            val date = day.date
            val weekday = "周" + "一二三四五六日"[date.dayOfWeek.value - 1] + if (day.slice.continuation) " 续" else ""
            if (!sums) {
                text(date.toString(), 46f, center, 9.5f, accent, if (green) small else fonts.bold, maxWidth = grid.project - 60f)
            } else if (blue) {
                text(if (crossYear) date.toString() else datePattern.format(date), 47f, center, 10f, accent,
                    fonts.bold, maxWidth = if (crossYear) 58f else 29f)
                if (!crossYear) text(weekday, 78f, center, 7.5f, muted, small, maxWidth = 30f)
            } else {
                text(if (crossYear) date.toString() else datePattern.format(date), 46f, center - 6f, 12.5f,
                    accent, fonts.serif, maxWidth = 78f)
                text(weekday, 46f, center + 9f, 8.2f, muted)
            }
            if (day.slice.summaryLines > 0) {
                day.totals.forEachIndexed { i, cents ->
                    val mid = center + (i - day.totals.lastIndex / 2f) * 14f
                    text(amount(cents), 549f, mid, if (blue) 11f else 12f, ink, fonts.bold, right, 81f)
                }
            } else if (day.totals.isNotEmpty()) text("接下页", 549f, center, 8.5f, muted, small, right)

            val ratio = grid.step * page.scale / PdfLineKind.ITEM.height
            var cursor = y + grid.padding * page.scale + day.slice.inset * ratio
            var previous: PdfLineKind? = null
            for (row in day.slice.lines) {
                val h = row.kind.height * ratio
                val mid = cursor + h / 2f
                if (row.kind == PdfLineKind.ITEM) {
                    if (options.includeTime) text(row.time, grid.project, mid, 8.1f, muted, fonts.sans, maxWidth = 29f)
                    text(row.title, project, mid, titleSize, ink, body, maxWidth = widths.getValue(PdfField.TITLE))
                    if (options.includeTags) text(row.tag, grid.tags, mid, tagSize, muted, small, maxWidth = widths.getValue(PdfField.TAG))
                    row.cents?.let { cents ->
                        val x = if (!sums && cents <= 0) 549f else 447f
                        text(amount(cents), x, mid, if (blue) 10.6f else 11.7f, ink, fonts.sans, right, 86f)
                    }
                } else {
                    val label = when (row.kind) {
                        PdfLineKind.PLACE -> "地点"
                        PdfLineKind.NOTE -> "备注"
                        else -> "日记"
                    }
                    line(project + 1f, cursor + 1f, project + 1f, cursor + h - 1f, accent, 1.4f)
                    if (previous != row.kind) text(label, project + 6f, mid, noteSize, accent, small)
                    text(row.title, project + 30f, mid, noteSize, muted, small, maxWidth = widths.getValue(PdfField.NOTE))
                }
                previous = row.kind
                cursor += h
            }
            y += height
            line(36f, y, 559f, y, rule, .65f)
        }
        if (blue && sums && page.count > 0) {
            val mid = minOf(777f, y + 17f)
            text("本页合计", 44f, mid, 9f, accent, fonts.bold)
            text("${page.count} 笔", if (mixed) 241f else 447f, mid, 9f, muted, small, right)
            if (mixed) text("收入 ${pdfAmount(page.income)}", 388f, mid, 10f, ink, fonts.bold, right, 137f)
            val value = if (mixed) "支出 ${pdfAmount(page.expense)}" else pdfAmount(page.expense + page.income)
            text(value, 549f, mid, 11.5f, accent, fonts.bold, right, if (mixed) 150f else 96f)
        }
        page.note?.let { closingNote(it, notebook = false) }
    }
}

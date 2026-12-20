package icu.freefeng.singleentry.data

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import java.time.LocalDate
import kotlin.math.abs

private const val TOP = 114f
private const val DAY_SPACE = 42 // 29 pt date strip, 3 pt inset and 10 pt gap
private const val MIN_ROW = 22
private const val EXTRA_LINE = 15
private const val NARROW = 250f
private const val WIDE = 523f

internal data class NotebookItem(val date: LocalDate, val lines: List<PdfLine>) {
    val extraHeight get() = (lines.size - 1) * EXTRA_LINE
    val minHeight get() = MIN_ROW + extraHeight
    val amount get() = lines.firstOrNull()?.cents
}

internal data class NotebookColumn(
    val items: List<NotebookItem>,
    val fromPrevious: Boolean,
    val toNext: Boolean,
    val capacity: Int
) {
    val groups = items.groupBy { it.date }
    private val reserved = DAY_SPACE * groups.size + items.sumOf { it.extraHeight }
    val rowHeight = minOf(39f, (capacity - reserved).toFloat() / items.size)
    val height = reserved + rowHeight * items.size
}

/**
 * Consider only breaks that fit one column. A two-state suffix cost keeps the columns in pairs,
 * avoids stranding a single right-hand column, and favours breaks between dates. Only a record
 * taller than an entire column needs to be split. Its amount stays on the first fragment.
 */
internal fun notebookColumns(
    records: List<NotebookItem>, summary: Boolean, single: Boolean = false
): List<NotebookColumn> {
    val capacity = if (summary) 650 else 670
    val maxLines = 1 + (capacity - DAY_SPACE - MIN_ROW) / EXTRA_LINE
    val items = records.flatMap { record ->
        when {
            record.lines.isEmpty() -> emptyList()
            record.lines.size <= maxLines -> listOf(record)
            else -> {
                val pieces = (record.lines.size + maxLines - 1) / maxLines
                record.lines.chunked((record.lines.size + pieces - 1) / pieces).map { record.copy(lines = it) }
            }
        }
    }
    if (items.isEmpty()) return emptyList()
    val cost = Array(2) { LongArray(items.size + 1) { Long.MAX_VALUE } }
    val next = Array(2) { IntArray(items.size) }
    cost[0][items.size] = 0
    fun sameDayAt(i: Int) = i in 1 until items.size && items[i - 1].date == items[i].date
    for (start in items.indices.reversed()) {
        var used = 0
        for (end in start + 1..items.size) {
            if (end == start + 1 || !sameDayAt(end - 1)) used += DAY_SPACE
            used += items[end - 1].minHeight
            if (used > capacity) break
            val free = (capacity - used).toLong()
            // Prefer a slightly fuller opening spread over pushing dense dates onto the last page.
            val whitespace = free * free + free * free * (items.size - start) / items.size / 2
            val penalty = if (sameDayAt(end)) 300_000L else 0L
            for (parity in 0..1) {
                val tail = cost[1 - parity][end]
                if (tail == Long.MAX_VALUE) continue
                val candidate = 1_000_000L + whitespace + penalty + tail
                if (candidate < cost[parity][start]) {
                    cost[parity][start] = candidate
                    next[parity][start] = end
                }
            }
        }
    }
    var parity = if (cost[0][0] == Long.MAX_VALUE || single && next[1][0] == items.size) 1 else 0
    return buildList {
        var start = 0
        while (start < items.size) {
            val end = next[parity][start]
            add(NotebookColumn(items.subList(start, end), sameDayAt(start), sameDayAt(end), capacity))
            start = end
            parity = 1 - parity
        }
    }
}

private val ink = pdfColor("183C31")
private val green = pdfColor("286049")
private val muted = pdfColor("536859")
private val sage = pdfColor("DEEBDE")
private val rule = pdfColor("BDCFBE")
private val ochre = pdfColor("D19144")
private val noteInk = pdfColor("875326")

private class NotebookGrid(private val snapshot: BillExportSnapshot, private val fonts: PdfFonts, val width: Float) {
    private val options = snapshot.options
    private val nameX = if (options.includeTime) 37f else 7f
    private val moneyWidth = if (width == WIDE) 90f else 50f
    private val amountX = width - 7f - moneyWidth
    private val tagX = amountX - if (width == WIDE) 140f else 63f
    private val nameWidth = (if (options.includeTags) tagX else amountX) - nameX - 6f
    private val tagWidth = amountX - tagX - 5f
    private val measure = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dotted = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = rule
        style = Paint.Style.STROKE
        strokeWidth = .45f
    }
    private val divider = Path().apply {
        var x = 6f
        while (x < width - 7f) {
            moveTo(x, 0f)
            lineTo(x + 1.5f, 0f)
            x += 4f
        }
    }

    private fun blocks(day: LocalDate, entry: LedgerEntry): NotebookItem {
        val lines = pdfEntryLines(entry, options, snapshot.zone) { value, field ->
            val title = field == PdfField.TITLE
            measure.typeface = if (title) fonts.hand else fonts.marker
            measure.textSize = if (title) 11.4f else 9.2f
            val w = when (field) {
                PdfField.TITLE -> nameWidth
                PdfField.TAG -> tagWidth
                PdfField.PLACE, PdfField.NOTE -> width - if (entry.type == EntryType.NOTE) 53f else 25f
            }
            pdfWrap(value) { text, start ->
                measure.breakText(text, start, minOf(text.length, start + 1024), true, w, null)
            }
        }
        return NotebookItem(day, lines)
    }

    fun rows() = snapshot.byDay.flatMap { (day, entries) ->
        val (notes, bills) = entries.partition { it.type == EntryType.NOTE }
        (bills + notes).map { blocks(day, it) }.filter { it.lines.isNotEmpty() }
    }

    fun draw(
        inkPage: PdfInk, x: Float, column: NotebookColumn, totals: Map<LocalDate, String>, subtotalY: Float, spacing: Float
    ) {
        var y = TOP
        for ((date, bills) in column.groups) {
            val carried = column.fromPrevious && date == column.items.first().date
            val more = column.toNext && date == column.items.last().date
            val dateText = if (snapshot.range.start.year != snapshot.range.end.year) date.toString()
                else "${date.monthValue} 月 ${date.dayOfMonth} 日"
            val weekday = "周" + "一二三四五六日"[date.dayOfWeek.value - 1] + if (carried) " · 续" else ""
            val headerY = y + 14.5f * spacing
            inkPage.box(x, y, width, 29f * spacing, sage, 6f)
            inkPage.text(dateText, x + 9f, headerY, 11.7f, ink, fonts.hand, maxWidth = 69f)
            inkPage.text(weekday, x + 83f, headerY, 9.1f, muted, fonts.marker, maxWidth = 36f)
            if (options.includeSummary) {
                val total = totals[date].orEmpty()
                val label = when {
                    more -> if (x == 36f) "接下栏" else "接下页"
                    carried && total.isNotEmpty() -> "全日 $total"
                    else -> total
                }
                inkPage.text(label, x + width - 9f, headerY, 11.3f, green, fonts.bold, Paint.Align.RIGHT, width - 132f)
            }
            y += 32f * spacing
            for ((index, bill) in bills.withIndex()) {
                bill.lines.forEachIndexed { i, row ->
                    val mid = y + (column.rowHeight / 2f + i * EXTRA_LINE) * spacing
                    drawRow(inkPage, row, x, mid, i == 0)
                }
                y += (column.rowHeight + bill.extraHeight) * spacing
                if (index < bills.lastIndex) {
                    val canvas = inkPage.canvas
                    canvas.save()
                    canvas.translate(x, y)
                    canvas.drawPath(divider, dotted)
                    canvas.restore()
                }
            }
            y += 10f * spacing
        }
        if (options.includeSummary) {
            inkPage.line(x, subtotalY, x + width, subtotalY, rule)
            val count = column.items.count { it.amount != null }
            inkPage.text("小计   $count 笔", x + 6f, subtotalY + 12f, 9.4f, muted, fonts.marker)
            inkPage.text(notebookTotal(column.items), x + width - 6f, subtotalY + 12f, 11.5f, green,
                fonts.bold, Paint.Align.RIGHT, width - 93f)
        }
    }

    private fun drawRow(page: PdfInk, row: PdfLine, x: Float, mid: Float, first: Boolean) {
        when (row.kind) {
            PdfLineKind.ITEM -> {
                if (row.time.isNotBlank()) page.text(row.time, x + 7f, mid, 8.1f, muted, fonts.sans, maxWidth = 25f)
                page.text(row.title, x + nameX, mid, 11.4f, ink, fonts.hand, maxWidth = nameWidth)
                if (options.includeTags) page.text(row.tag, x + tagX, mid, 9.2f, muted, fonts.marker, maxWidth = tagWidth)
                row.cents?.let { cents ->
                    val prefix = if (cents > 0) "+" else if (snapshot.incomeCount > 0) "−" else ""
                    page.text(prefix + pdfAmount(abs(cents)), x + width - 7f, mid, 11.8f,
                        if (cents > 0) green else ink, fonts.sans, Paint.Align.RIGHT, moneyWidth)
                }
            }
            PdfLineKind.PLACE -> {
                page.circle(x + 10f, mid, 1.6f, green)
                page.text(row.title, x + 18f, mid, 9.2f, muted, fonts.marker, maxWidth = width - 25f)
            }
            PdfLineKind.NOTE, PdfLineKind.DAY_NOTE -> {
                val daily = row.kind == PdfLineKind.DAY_NOTE
                page.line(x + 10f, mid - 5.5f, x + 10f, mid + 5.5f, ochre, 2f)
                if (daily && first) page.text("日记", x + 18f, mid, 9f, noteInk, fonts.marker)
                val offset = if (daily) 46f else 18f
                page.text(row.title, x + offset, mid, 9.2f, noteInk, fonts.marker, maxWidth = width - offset - 7f)
            }
        }
    }
}

internal fun notebookTotal(items: List<NotebookItem>): String {
    var income = 0L
    var expense = 0L
    for (item in items) {
        val cents = item.amount ?: continue
        if (cents > 0) income += cents else expense -= cents
    }
    return when {
        income > 0 && expense > 0 -> "支 ¥${pdfAmount(expense)}   收 ¥${pdfAmount(income)}"
        income > 0 -> "+¥${pdfAmount(income)}"
        expense > 0 -> "¥${pdfAmount(expense)}"
        else -> ""
    }
}

internal fun notebookSpan(first: LocalDate, last: LocalDate): String {
    val from = "${first.monthValue} 月 ${first.dayOfMonth} 日"
    return when {
        first == last -> from
        first.year != last.year -> "$first 至 $last"
        first.month != last.month -> "${from}至 ${last.monthValue} 月 ${last.dayOfMonth} 日"
        else -> "${from}至 ${last.dayOfMonth} 日"
    }
}

internal fun drawNotebookDetails(snapshot: BillExportSnapshot, fonts: PdfFonts, newPage: () -> Canvas) =
    drawNotebookPages(snapshot, fonts, firstOnly = false, newPage = newPage)

internal fun drawNotebookPreview(canvas: Canvas, snapshot: BillExportSnapshot, fonts: PdfFonts) =
    drawNotebookPages(snapshot, fonts, firstOnly = true) { canvas }

// Scale the gaps in both columns together, including any wrapped annotations and date strips.
// Changing only the base row height would collapse very long notes on a full last page.
internal fun notebookSpacing(height: Float, closing: Boolean): Float =
    if (closing && height > 600f) 600f / height else 1f

private fun drawNotebookPages(
    snapshot: BillExportSnapshot, fonts: PdfFonts, firstOnly: Boolean, newPage: () -> Canvas
) {
    var grid = NotebookGrid(snapshot, fonts, if (snapshot.entries.size <= 8) WIDE else NARROW)
    var items = grid.rows()
    if (grid.width == WIDE && items.sumOf { it.minHeight } + snapshot.byDay.size * DAY_SPACE > 650) {
        grid = NotebookGrid(snapshot, fonts, NARROW)
        items = grid.rows()
    }
    val totals = if (snapshot.options.includeSummary) items.groupBy { it.date }.mapValues { notebookTotal(it.value) }
        else emptyMap()
    val columns = notebookColumns(items, snapshot.options.includeSummary, grid.width == WIDE)
    // Use the exact same pagination as the saved document; never paint later pages onto the bitmap.
    for ((index, pair) in columns.asSequence().chunked(2).withIndex()) {
        val page = PdfInk(newPage(), fonts)
        val start = pair.first().items.first().date
        val end = pair.last().items.last().date
        val period = when {
            start.year != end.year -> "${start.year} 至 ${end.year} 年"
            start.month != end.month -> "${start.year} 年"
            else -> "${start.year} 年 ${start.monthValue} 月"
        }
        val field = if (snapshot.options.includeTags) "项目、标签" else "项目"
        val flow = if (snapshot.incomeCount == 0) "支出" else if (snapshot.expenseCount == 0) "收入" else "收支"
        page.text("single entry", 37f, 39f, 13f, ink, fonts.serif)
        page.text("$period    /    每日手账", 558f, 39f, 10f, muted, fonts.marker, Paint.Align.RIGHT)
        page.line(36f, 55f, 559f, 55f, rule)
        page.text(notebookSpan(start, end), 36f, 82f, 19f, ink, fonts.hand, maxWidth = 322f)
        page.text("${field}与${flow}金额（元）", 559f, 82f, 10.4f, muted, fonts.marker, Paint.Align.RIGHT, 187f)
        val note = if ((index + 1) * 2 >= columns.size) pdfClosingNote(snapshot) else null
        val height = pair.maxOf { it.height }
        val spacing = notebookSpacing(height, note != null)
        val subtotalY = minOf(768f, TOP + height * spacing + 4f)
        pair.forEachIndexed { columnIndex, column ->
            grid.draw(page, if (columnIndex == 0) 36f else 309f, column, totals, subtotalY, spacing)
        }
        if (note != null) page.closingNote(note, notebook = true)
        if (firstOnly) return
    }
}

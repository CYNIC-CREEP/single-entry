package icu.freefeng.singleentry.data

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

internal data class PdfBlueDay(val date: LocalDate, val total: Long, val count: Int, val largest: Long)

internal data class PdfBlueStats(
    val income: Boolean, val total: Long, val count: Int, val daily: Long, val median: Long, val maximum: Long,
    val groups: List<Pair<String, Long>>, val days: List<PdfBlueDay>, val shops: List<BillShop>
)

/** When tags are excluded, amount bands keep the chart useful without reconstructing a category. */
private fun amountBand(cents: Long): String = when {
    cents < 1_000 -> "不足 10 元"
    cents < 2_000 -> "10 至不足 20 元"
    cents < 5_000 -> "20 至不足 50 元"
    cents < 10_000 -> "50 至不足 100 元"
    cents < 50_000 -> "100 至不足 500 元"
    else -> "500 元及以上"
}

internal fun pdfBlueStats(snapshot: BillExportSnapshot): PdfBlueStats {
    val income = snapshot.expenseCount == 0
    val flow = if (income) EntryType.INCOME else EntryType.EXPENSE
    val rows = snapshot.entries.filter { it.type == flow }
    val sorted = rows.map { it.amountCents }.sorted()
    val n = sorted.size
    val median = when {
        n == 0 -> 0L
        n % 2 == 1 -> sorted[n / 2]
        else -> {
            val lower = sorted[n / 2 - 1]
            val diff = sorted[n / 2] - lower
            lower + diff / 2 + diff % 2
        }
    }
    val total = if (income) snapshot.incomeCents else snapshot.expenseCents
    val daily = BigDecimal.valueOf(total).divide(BigDecimal.valueOf(snapshot.calendarDays.coerceAtLeast(1L)),
        0, RoundingMode.HALF_UP).longValueExact()
    val groups = if (snapshot.options.includeTags) pdfGroups(snapshot) else rows.groupBy { amountBand(it.amountCents) }
        .map { (label, items) -> label to items.sumOf { it.amountCents } }.sortedByDescending { it.second }
    val days = rows.groupBy(snapshot::dateOf).map { (date, items) ->
        PdfBlueDay(date, items.sumOf { it.amountCents }, items.size, items.maxOf { it.amountCents })
    }.sortedByDescending { it.total }
    return PdfBlueStats(income, total, n, daily, median, sorted.lastOrNull() ?: 0L, groups, days, billShops(snapshot))
}

private val blue = pdfColor("1B4DC8")
private val dark = pdfColor("162840")
private val secondary = pdfColor("546883")
private val divider = pdfColor("CEDBEA")
private val white = pdfColor("FFFFFF")
private val right get() = Paint.Align.RIGHT
private val center get() = Paint.Align.CENTER

private fun share(value: Long, total: Long) = String.format(Locale.CHINA, "%.1f%%", 100.0 * value / total.coerceAtLeast(1L))

internal fun drawBlueCover(canvas: Canvas, snapshot: BillExportSnapshot, fonts: PdfFonts) {
    val p = PdfInk(canvas, fonts)
    val stats = pdfBlueStats(snapshot)
    val flow = if (stats.income) "收入" else "支出"
    val range = snapshot.range
    val month = range.period == BillExportPeriod.MONTH
    val year = range.period == BillExportPeriod.YEAR
    val name = when {
        month -> pdfReportTitle(range).removeSuffix("账本")
        year -> "${range.start.year} 年"
        range.start == range.end -> "当日"
        else -> "本期"
    }
    val period = when {
        month -> range.start.format(DateTimeFormatter.ofPattern("yyyy.MM", Locale.ROOT))
        year -> range.start.year.toString()
        else -> "收支明细"
    }
    val date = DateTimeFormatter.ofPattern(if (range.start.year == range.end.year && (month || year)) "MM.dd" else "yyyy.MM.dd", Locale.ROOT)
    val dates = if (range.start == range.end) range.start.format(date) else "${range.start.format(date)} — ${range.end.format(date)}"
    with(p) {
        box(0f, 0f, 595f, 232f, blue)
        text("SINGLE ENTRY     /     $period", 36f, 32f, 10f, pdfColor("DDEAFF"), fonts.bold, maxWidth = 238f)
        text("收支报告    $dates", 559f, 32f, 10f, white, fonts.bold, right, 270f)
        line(36f, 48f, 559f, 48f, pdfColor("688DF6"))
        text("$name$flow", 36f, 82f, 18f, white, fonts.bold, maxWidth = 215f)
        text(pdfAmount(stats.total), 34f, 128f, 48f, white, fonts.bold, maxWidth = 217f)
        text("人民币元    /    ${stats.count} 笔", 39f, 169f, 10f, pdfColor("DFE9FF"))
        if (snapshot.incomeCount > 0 && snapshot.expenseCount > 0) {
            text("收入 ${pdfAmount(snapshot.incomeCents)}     /     结余 ${pdfAmount(snapshot.balanceCents)}",
                39f, 199f, 9.5f, white, maxWidth = 214f)
        }
        drawTrend(snapshot)
        listOf(
            "日均$flow" to pdfAmount(stats.daily), "笔均$flow" to pdfAverage(stats.total, stats.count),
            "单笔中位数" to pdfAmount(stats.median), "最大单笔" to pdfAmount(stats.maximum)
        ).forEachIndexed { i, (label, value) ->
            val x = 36f + i * 136f
            if (i != 0) line(x - 12f, 255f, x - 12f, 299f, divider)
            text(label, x, 261f, 9.5f, secondary)
            text(value, x, 287f, 19f, dark, fonts.bold, maxWidth = 114f)
        }
        line(36f, 317f, 559f, 317f, dark, .9f)
        drawStructure(stats, flow, snapshot.options.includeTags)
        line(36f, 485f, 559f, 485f, dark, .9f)
        val hasAnalysis = pdfAnalysisText(snapshot).isNotBlank()
        drawComparison(stats, flow, hasAnalysis)
        if (!hasAnalysis) {
            val peak = stats.days.firstOrNull() ?: return
            box(36f, 706f, 523f, 66f, pdfColor("F0F5FC"))
            box(36f, 706f, 3f, 66f, blue)
            listOf("有${flow}的天数" to "${stats.days.size} 天", "${flow}最高日" to peak.date.toString(),
                "当日$flow（元）" to pdfAmount(peak.total)).forEachIndexed { i, (label, value) ->
                val x = 51f + i * 172f
                text(label, x, 725f, 9f, secondary)
                text(value, x, 751f, 14f, blue, fonts.bold, maxWidth = 145f)
            }
        }
    }
}

private fun PdfInk.drawTrend(snapshot: BillExportSnapshot) {
    val series = pdfSeries(snapshot)
    val maximum = series.maxOfOrNull { it.cents }?.takeIf { it > 0 } ?: return
    fun x(i: Int) = if (series.size == 1) 412f else 280f + 263f * i / series.lastIndex
    fun y(i: Int) = 175f - 88f * (series[i].cents.toDouble() / maximum).toFloat()
    repeat(3) { i ->
        val level = 175f - 34f * i
        line(280f, level, 554f, level, pdfColor("507AE1"), .55f)
    }
    if (series.size > 1) {
        val area = Path().apply {
            moveTo(x(0), 175f)
            series.indices.forEach { lineTo(x(it), y(it)) }
            lineTo(x(series.lastIndex), 175f)
            close()
        }
        canvas.drawPath(area, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pdfColor("426EE2") })
        for (i in 1..series.lastIndex) line(x(i - 1), y(i - 1), x(i), y(i), pdfColor("E5F0FF"), 1.5f)
    } else {
        line(x(0), 175f, x(0), y(0), pdfColor("E5F0FF"), 1.5f)
    }
    val marked = mutableListOf<Float>()
    for (i in series.indices.sortedByDescending { series[it].cents }) {
        if (marked.size == 2 || series[i].cents <= 0L) break
        val labelX = x(i).coerceIn(300f, 526f)
        if (marked.any { abs(it - labelX) < 70f }) continue
        marked += labelX
        circle(x(i), y(i), 3.4f, pdfColor("A1F4D4"))
        text(pdfAmount(series[i].cents), labelX, y(i) - 14f, 10.5f, white, fonts.bold, center, 64f)
    }
    val date = DateTimeFormatter.ofPattern("MM/dd", Locale.ROOT)
    val marks = (0..3).map { (it * series.lastIndex / 3f).roundToInt() }.distinct()
    for (i in marks) {
        val label = if (snapshot.calendarDays <= 31) snapshot.range.start.plusDays(i.toLong()).format(date) else series[i].label
        text(label, x(i), 191f, 8.5f, pdfColor("DBE8FF"), fonts.sans, center, 32f)
    }
}

private fun PdfInk.drawStructure(stats: PdfBlueStats, flow: String, tags: Boolean) {
    val groups = groupsWithRemainder(stats.groups, 6)
    val colors = listOf(blue, pdfColor("3886D2"), pdfColor("248782"), pdfColor("8BAFBF"), pdfColor("B2C8E8"), pdfColor("DDE5EE"))
    text(if (tags) "${flow}结构" else "${flow}金额分布", 36f, 346f, 15f, dark, fonts.bold)
    val note = when {
        !tags -> "按单笔金额分组"
        stats.groups.size > 3 -> "前三类占本期 ${share(stats.groups.take(3).sumOf { it.second }, stats.total)}"
        else -> "共 ${stats.groups.size} 类"
    }
    text(note, 559f, 346f, 10f, blue, fonts.bold, right)
    var barX = 36f
    groups.forEachIndexed { i, (title, amount) ->
        val width = (523.0 * amount / stats.total.coerceAtLeast(1L)).toFloat()
        if (width > 0) box(barX, 371f, (width - 1.25f).coerceAtLeast(.1f), 16f, colors[i])
        barX += width
        val x = 36f + 270f * (i / 3)
        val y = 410f + 25f * (i % 3)
        box(x, y - 4f, 8f, 8f, colors[i])
        text(title, x + 17f, y, 9.5f, dark, maxWidth = 85f)
        text(pdfAmount(amount), x + 173f, y, 11f, dark, fonts.bold, right, 67f)
        text(share(amount, stats.total), x + 250f, y, 10.5f, secondary, fonts.sans, right, 68f)
    }
}

private fun PdfInk.drawComparison(stats: PdfBlueStats, flow: String, hasAnalysis: Boolean) {
    val shops = stats.shops.isNotEmpty()
    text(if (shops) "店铺比较" else "单日${flow}排行", 36f, 514f, 15f, dark, fonts.bold)
    val count = if (shops) stats.shops.size else stats.days.size
    val scope = if (shops) "按已记录店铺的支出排序" else "按日期汇总"
    text(if (count > 5) "$scope   /   前 5 名" else scope, 559f, 514f, 8.5f, secondary, fonts.sans, right)
    box(36f, 535f, 523f, 23f, pdfColor("E8EFFD"))
    val positions = listOf(46f, 206f, 273f, 395f, 469f, 549f)
    val widths = listOf(114f, 42f, 61f, 112f, 68f, 68f)
    val headings = listOf(if (shops) "店铺" else "日期", "笔数", if (shops) "记账天数" else "最大单笔",
        "$flow / 元", "笔均 / 元", "占总$flow")
    fun drawCells(values: List<String>, y: Float, header: Boolean) {
        values.forEachIndexed { i, value ->
            text(value, positions[i], y, if (header) 8.5f else if (i == 0) 9.3f else 10.4f,
                if (header) blue else dark, if (header || i == 3) fonts.bold else fonts.sans,
                if (i == 0) Paint.Align.LEFT else right, widths[i])
        }
    }
    drawCells(headings, 546f, true)
    for (index in 0 until minOf(count, 5)) {
        val cells = if (shops) {
            val shop = stats.shops[index]
            listOf(shop.name, shop.count.toString(), shop.days.toString(), pdfAmount(shop.expenseCents),
                pdfAverage(shop.expenseCents, shop.count), share(shop.expenseCents, stats.total))
        } else {
            val day = stats.days[index]
            listOf(day.date.toString(), day.count.toString(), pdfAmount(day.largest), pdfAmount(day.total),
                pdfAverage(day.total, day.count), share(day.total, stats.total))
        }
        val step = if (hasAnalysis) 20.5f else 25f
        val y = 558f + (index + .5f) * step
        drawCells(cells, y, false)
        line(36f, y + step / 2, 559f, y + step / 2, divider, .5f)
    }
}

package icu.freefeng.singleentry.data

import android.graphics.Canvas
import android.graphics.Paint
import java.time.temporal.ChronoUnit
import java.time.YearMonth
import java.util.Locale

private val right = Paint.Align.RIGHT
private val middle = Paint.Align.CENTER
private val greenInk = pdfColor("183C31")
private val greenMuted = pdfColor("536859")
private val greenAccent = pdfColor("286049")
private val greenRule = pdfColor("BDCFBE")
private val amber = pdfColor("B44820")
private val charcoal = pdfColor("302B24")
private val warmGray = pdfColor("776B5D")
private val beige = pdfColor("E0D8CB")

private val BillExportSnapshot.incomeOnly get() = expenseCount == 0
private val BillExportSnapshot.focusCents get() = if (incomeOnly) incomeCents else expenseCents
private val BillExportSnapshot.focusLabel get() = if (incomeOnly) "收入" else "支出"
private val BillExportSnapshot.groupTitle get() = if (incomeOnly) "收入来源" else "支出分类"

private fun BillExportSnapshot.rangeText(): String = "${range.start}  至  ${range.end}"
private fun BillExportSnapshot.dailyTotals() = byDay.mapValues { (_, rows) ->
    val flow = if (incomeOnly) EntryType.INCOME else EntryType.EXPENSE
    rows.filter { it.type == flow }.sumOf { it.amountCents }
}

private fun BillExportSnapshot.summaryItems() = when {
    expenseCount > 0 && incomeCount > 0 -> listOf(
        "收入" to pdfAmount(incomeCents), "结余" to pdfAmount(balanceCents), "日均支出" to pdfAmount(dailyExpenseCents)
    )
    else -> listOf(
        "日均$focusLabel" to pdfAverage(focusCents, calendarDays.toInt()),
        "笔均$focusLabel" to pdfAverage(focusCents, transactionCount),
        "记账天数" to "${activeDays} 天"
    )
}

internal fun drawCitrusCover(canvas: Canvas, snapshot: BillExportSnapshot, fonts: PdfFonts) = with(PdfInk(canvas, fonts)) {
    val total = snapshot.focusCents
    val series = pdfSeries(snapshot)
    val hasProse = pdfAnalysisText(snapshot).isNotBlank()
    text("single entry", 36f, 35f, 15f, charcoal, fonts.serif)
    text("小橘账本    /    ${snapshot.range.start.year}", 559f, 35f, 10f, warmGray, fonts.sans, right)
    line(36f, 55f, 559f, 55f, charcoal, .95f)
    oranges()
    text(pdfReportTitle(snapshot.range), 36f, 104f, 34f, charcoal, fonts.bold, maxWidth = 293f)
    text("${snapshot.rangeText()}    ·    ${snapshot.transactionCount} 笔", 37f, 144f, 11f, warmGray, maxWidth = 288f)
    text("本期${snapshot.focusLabel}（元）", 36f, 201f, 11f, amber, fonts.bold)
    text(pdfAmount(total), 34f, 248f, 49f, charcoal, fonts.serif, maxWidth = 246f)
    snapshot.summaryItems().forEachIndexed { i, (title, value) ->
        val x = 299f + 90f * i
        text(title, x, 229f, 9.5f, warmGray)
        text(value, x, 255f, 16f, charcoal, fonts.serif, maxWidth = 80f)
    }
    line(36f, 291f, 559f, 291f, charcoal, .85f)
    val peak = series.maxOfOrNull { it.cents } ?: 0L
    val period = when {
        snapshot.calendarDays <= 31L -> "每日"
        ChronoUnit.MONTHS.between(YearMonth.from(snapshot.range.start), YearMonth.from(snapshot.range.end)) < 12 -> "每月"
        else -> "分段"
    }
    text(period + snapshot.focusLabel, 36f, 322f, 15f, charcoal, fonts.bold)
    text("单位：元", 559f, 322f, 9f, warmGray, fonts.sans, right)
    val bottom = if (hasProse) 442f else 473f
    val height = bottom - 369f
    val slot = 523f / series.size.coerceAtLeast(1)
    val width = minOf(39f, slot * .56f)
    for (i in 0..2) line(36f, bottom - i * height / 2f, 559f, bottom - i * height / 2f, beige, .5f)
    val maxIndex = series.indexOfFirst { it.cents == peak }
    val runnerUp = series.indices.filter { i ->
        series[i].cents > 0 && kotlin.math.abs(i - maxIndex) * slot >= 108f
    }.maxByOrNull { series[it].cents }
    val step = if (series.size > 21) 2 else 1
    series.forEachIndexed { i, value ->
        val x = 36f + (i + .5f) * slot
        val h = height * (value.cents.toDouble() / peak.coerceAtLeast(1)).toFloat()
        val highlighted = i == maxIndex || i == runnerUp
        if (h > 0f) box(x - width / 2, bottom - h.coerceAtLeast(1f), width, h.coerceAtLeast(1f),
            if (highlighted) amber else pdfColor("E8AB76"), 2f)
        if (i % step == 0 || i == series.lastIndex) {
            text(value.label, x, bottom + 15f, 9f, if (i == maxIndex) amber else warmGray,
                fonts.sans, middle, slot - 2f)
        }
        if (highlighted && value.cents > 0) {
            text(pdfAmount(value.cents), x.coerceIn(77f, 518f), bottom - h - 13f, 11f, amber, fonts.bold, middle, 80f)
        }
    }
    line(36f, bottom + 37f, 559f, bottom + 37f, beige)
    val titleY = bottom + 64f
    val end = if (hasProse) 657f else 765f
    val groups = groupsWithRemainder(pdfGroups(snapshot), 6)
    val shopRows = billShops(snapshot).sortedByDescending { it.count }.take(6)
    val daily = snapshot.dailyTotals().filterValues { it > 0L }.toList().sortedByDescending { it.second }.take(6)
    val gap = (end - titleY - 27f) / 6f
    text(if (groups.isNotEmpty()) snapshot.groupTitle else "按日期看${snapshot.focusLabel}",
        36f, titleY, 14f, charcoal, fonts.bold)
    line(306f, titleY - 7f, 306f, end, beige)
    val totals = groups.ifEmpty { daily.map { it.first.toString() to it.second } }
    val highest = totals.maxOfOrNull { it.second }?.coerceAtLeast(1L) ?: 1L
    totals.forEachIndexed { i, (name, cents) ->
        val y = titleY + 23f + (i + .5f) * gap
        text(name, 36f, y, 10.3f, charcoal, fonts.sans, maxWidth = 63f)
        box(105f, y - 3f, 84f, 6f, pdfColor("F1E5D6"), 3f)
        box(105f, y - 3f, 84f * cents / highest, 6f, if (i == 0) amber else pdfColor("D69A66"), 3f)
        text(pdfAmount(cents), 246f, y, 10.5f, charcoal, fonts.bold, right, 52f)
        text(String.format(Locale.CHINA, "%.1f%%", 100.0 * cents / total.coerceAtLeast(1)), 290f,
            y, 9f, warmGray, fonts.sans, right, 40f)
    }
    if (shopRows.isNotEmpty()) {
        text("常去的店", 325f, titleY, 14f, charcoal, fonts.bold)
        text("笔数", 479f, titleY, 9f, warmGray, fonts.sans, right)
        text("支出 / 元", 559f, titleY, 9f, warmGray, fonts.sans, right)
        shopRows.forEachIndexed { i, shop ->
            val y = titleY + 23f + (i + .5f) * gap
            text(shop.name, 325f, y, 10.3f, charcoal, maxWidth = 110f)
            text(shop.count.toString(), 479f, y, 10f, warmGray, fonts.sans, right, 38f)
            text(pdfAmount(shop.expenseCents), 559f, y, 11f, charcoal, fonts.bold, right, 71f)
            if (i < shopRows.lastIndex) line(325f, y + gap / 2f, 559f, y + gap / 2f, beige, .45f)
        }
    } else {
        text("单笔${snapshot.focusLabel}", 325f, titleY, 14f, charcoal, fonts.bold)
        val type = if (snapshot.incomeOnly) EntryType.INCOME else EntryType.EXPENSE
        snapshot.entries.asSequence().filter { it.type == type }.sortedByDescending { it.amountCents }
            .take(6).forEachIndexed { i, entry ->
                val y = titleY + 23f + (i + .5f) * gap
                text(entry.title, 325f, y, 10.3f, charcoal, maxWidth = 145f)
                text(pdfAmount(entry.amountCents), 559f, y, 11f, charcoal, fonts.bold, right, 80f)
            }
    }
}

internal fun drawNotebookCover(canvas: Canvas, snapshot: BillExportSnapshot, fonts: PdfFonts) = with(PdfInk(canvas, fonts)) {
    val hasAnalysis = pdfAnalysisText(snapshot).isNotBlank()
    text("single entry", 36f, 32f, 14f, greenInk, fonts.serif)
    text("生活手账   /   ${snapshot.range.label}", 559f, 32f, 11.3f, greenAccent, fonts.marker, right, 341f)
    line(36f, 52f, 559f, 52f, greenRule)
    stationeryShop()
    val heading = when (snapshot.range.period) {
        BillExportPeriod.MONTH -> pdfReportTitle(snapshot.range).removeSuffix("账本") + "的日常"
        BillExportPeriod.YEAR -> "${snapshot.range.start.year} 年的日常"
        BillExportPeriod.CUSTOM -> pdfReportTitle(snapshot.range)
    }
    text(heading, 35f, 101f, 34f, greenInk, fonts.hand, maxWidth = 268f)
    val count = if (snapshot.incomeOnly) snapshot.incomeCount else snapshot.expenseCount
    text("${snapshot.rangeText()}   ·   ${count} 笔${snapshot.focusLabel}", 37f, 142f, 11.5f, greenMuted, fonts.marker, maxWidth = 272f)
    text("¥${pdfAmount(snapshot.focusCents)}", 35f, 191f, 39f, greenInk, fonts.serif, maxWidth = 265f)
    val values = snapshot.summaryItems().take(2).joinToString("  ·  ") { "${it.first} ${it.second} 元" }
    text(values, 37f, 229f, 11.2f, greenAccent, fonts.marker, maxWidth = 265f)
    line(36f, 258f, 559f, 258f, greenRule)
    val sameMonth = YearMonth.from(snapshot.range.start) == YearMonth.from(snapshot.range.end)
    text(snapshot.focusLabel + if (sameMonth) "日历" else "走势", 36f, 289f, 18f, greenInk, fonts.hand)
    text(if (sameMonth) "格内为当日${snapshot.focusLabel}（元）" else "单位：元", 559f, 289f, 10f, greenMuted, fonts.marker, right)
    if (sameMonth) drawCalendar(snapshot) else drawPeriodGrid(snapshot)
    line(36f, 551f, 559f, 551f, greenRule)
    val shops = billShops(snapshot).sortedByDescending { it.count }.take(3)
    val groups = pdfGroups(snapshot)
    val rows = when {
        shops.isNotEmpty() -> shops.map { Triple(it.name, "${it.count} 笔   ·   ${pdfAmount(it.expenseCents)} 元",
            "笔均 ${pdfAverage(it.expenseCents, it.count)} 元") }
        groups.isNotEmpty() -> groups.take(3).map {
            Triple(it.first, "¥${pdfAmount(it.second)}", String.format(Locale.CHINA, "占比 %.1f%%", 100.0 * it.second / snapshot.focusCents.coerceAtLeast(1)))
        }
        else -> snapshot.dailyTotals().filterValues { it > 0 }.toList().sortedByDescending { it.second }.take(3).map {
            Triple(it.first.toString(), "¥${pdfAmount(it.second)}", "当天" + snapshot.focusLabel)
        }
    }
    text(when {
        shops.isNotEmpty() -> "常去的店"
        groups.isNotEmpty() -> snapshot.groupTitle
        else -> "按日期看${snapshot.focusLabel}"
    }, 36f, if (hasAnalysis) 572f else 582f, 18f, greenInk, fonts.hand)
    val col = 535f / rows.size.coerceAtLeast(1)
    val nameY = if (hasAnalysis) 602f else 623f
    val amountY = if (hasAnalysis) 628f else 652f
    val detailY = if (hasAnalysis) 649f else 674f
    rows.forEachIndexed { i, (name, amount, detail) ->
        val x = 36f + i * col
        if (i > 0) line(x - 8f, nameY - 14f, x - 8f, detailY + 8f, greenRule)
        circle(x + 11f, nameY, 10f, if (i == 0) greenAccent else pdfColor("BE7C31"))
        text((i + 1).toString(), x + 11f, nameY, 10f, pdfColor("FFFFFF"), fonts.bold, middle)
        text(name, x + 30f, nameY, 14f, greenInk, fonts.hand, maxWidth = col - 48f)
        text(amount, x + 1f, amountY, 11.5f, greenInk, fonts.marker, maxWidth = col - 22f)
        text(detail, x + 1f, detailY, 10.4f, greenMuted, fonts.marker, maxWidth = col - 22f)
    }
    if (!hasAnalysis) {
        val showGroups = shops.isNotEmpty() && groups.isNotEmpty()
        val list = if (showGroups) groups else snapshot.dailyTotals().filterValues { it > 0 }.toList()
            .sortedByDescending { it.second }.map { it.first.toString() to it.second }
        if (list.isNotEmpty()) {
            box(36f, 707f, 523f, 64f, pdfColor("E6EFE4"), 9f)
            text(if (showGroups) snapshot.groupTitle else snapshot.focusLabel + "最高的日子",
                51f, 727f, 11.5f, greenAccent, fonts.bold)
            val items = list.take(3).joinToString("     ·     ") { "${it.first}  ¥${pdfAmount(it.second)}" }
            text(items, 51f, 751f, 11.6f, greenInk, fonts.marker, maxWidth = 490f)
        }
    }
}

private fun PdfInk.drawCalendar(snapshot: BillExportSnapshot) {
    val totals = snapshot.dailyTotals()
    val peak = totals.values.maxOrNull()?.coerceAtLeast(1) ?: 1L
    val range = snapshot.range
    val offset = range.start.dayOfWeek.value - 1
    val weeks = (offset + snapshot.calendarDays.toInt() + 6) / 7
    val pitch = minOf(72f, 192f / weeks.coerceAtLeast(1))
    val top = 341f + (192f - pitch * weeks) / 2
    val heading = if (weeks <= 2) top - 18f else 322f
    "一二三四五六日".forEachIndexed { i, d ->
        text("周$d", 71f + i * 75.5f, heading, 11f, greenAccent, fonts.marker, middle)
    }
    if (offset > 0) calendarSprig(71f, top + pitch / 2f)
    for (i in 0 until snapshot.calendarDays.toInt()) {
        val day = range.start.plusDays(i.toLong())
        val cents = totals[day] ?: 0L
        val x = 36f + ((offset + i) % 7) * 75.5f
        val y = top + ((offset + i) / 7) * pitch
        drawPeriodCell(x, y, 70f, pitch - 5f, day.dayOfMonth.toString(), cents, peak)
    }
    val remaining = weeks * 7 - offset - snapshot.calendarDays.toInt()
    if (remaining >= 3 && pitch >= 42f) {
        val high = totals.maxByOrNull { it.value } ?: return
        val x = 36f + (7 - remaining) * 75.5f
        val y = top + (weeks - 1) * pitch
        val w = 559f - x
        box(x, y, w, pitch - 5f, pdfColor("F6E8C6"), 8f)
        text("单日${snapshot.focusLabel}最高", x + 13f, y + (pitch - 5f) * .32f, 10f, greenMuted, fonts.marker)
        text("${high.key.monthValue} 月 ${high.key.dayOfMonth} 日   ·   ¥${pdfAmount(high.value)}",
            x + 13f, y + (pitch - 5f) * .70f, 12f, greenInk, fonts.hand, maxWidth = w - 22f)
    }
}

private fun PdfInk.drawPeriodGrid(snapshot: BillExportSnapshot) {
    val data = pdfSeries(snapshot)
    val peak = data.maxOfOrNull { it.cents }?.coerceAtLeast(1) ?: 1L
    val columns = when { data.size <= 12 -> 4; data.size <= 24 -> 6; else -> 7 }
    val rows = (data.size + columns - 1) / columns
    val pitch = minOf(78f, 219f / rows.coerceAtLeast(1))
    data.forEachIndexed { i, value ->
        val x = 36f + i % columns * (528f / columns)
        val y = 313f + (219f - pitch * rows) / 2 + i / columns * pitch
        drawPeriodCell(x, y, 528f / columns - 5f, pitch - 5f, value.label, value.cents, peak)
    }
}

private fun PdfInk.drawPeriodCell(
    x: Float, y: Float, width: Float, height: Float, label: String, cents: Long, peak: Long
) {
    val ratio = cents.toDouble() / peak
    val dark = ratio >= .58
    val shade = when {
        dark -> "285846"
        ratio >= .22 -> "A4C5A6"
        ratio >= .10 -> "CFDFC9"
        else -> "E8EEE3"
    }
    box(x, y, width, height, pdfColor(shade), minOf(8f, height / 5f))
    val small = height < 38f
    text(label, x + 7f, y + if (small) 7f else 12f, if (small) 7.5f else 9.4f,
        if (dark) pdfColor("F2D998") else greenMuted, fonts.bold)
    text(if (cents == 0L) "—" else pdfAmount(cents), x + width / 2, y + height * .655f, if (small) 10f else 13f,
        if (dark) pdfColor("FFFFFF") else greenInk, fonts.bold, middle, width - 10f)
}

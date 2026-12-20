package icu.freefeng.singleentry.data

import android.graphics.Paint
import java.time.LocalDate
import java.time.YearMonth

private fun BillExportRange.notePeriod(): String = when {
    start == end -> "${start.monthValue} 月 ${start.dayOfMonth} 日"
    start.year != end.year -> "${start.year} 年 ${start.monthValue} 月 ${start.dayOfMonth} 日到 ${end.year} 年 ${end.monthValue} 月 ${end.dayOfMonth} 日"
    start.dayOfYear == 1 && end.dayOfYear == end.lengthOfYear() -> "${start.year} 年"
    start.month != end.month -> "${start.monthValue} 月 ${start.dayOfMonth} 日到 ${end.monthValue} 月 ${end.dayOfMonth} 日"
    start.dayOfMonth != 1 -> "${start.monthValue} 月 ${start.dayOfMonth} 日到 ${end.dayOfMonth} 日"
    end.dayOfMonth == end.lengthOfMonth() -> "${start.monthValue} 月"
    else -> "${start.monthValue} 月的前 ${end.dayOfMonth} 天"
}

/** A short, local observation, using only the exported dates, amounts and optional primary groups.
 * A gap in the records says nothing about what the user actually did on that day. */
internal fun pdfClosingNote(snapshot: BillExportSnapshot): String? {
    if (!snapshot.options.includeSummary || snapshot.pdfStyle == PdfStyle.CITRUS) return null
    val period = snapshot.range.notePeriod()
    fun money(cents: Long) = pdfAmount(cents).removeSuffix(".00") + " 元"
    val costs = snapshot.entries.filter { it.type == EntryType.EXPENSE && it.amountCents > 0L }
    if (costs.isEmpty()) {
        if (snapshot.incomeCount == 0) return null
        if (snapshot.incomeCount == 1) return "${period}只记了一笔收入，是 ${money(snapshot.incomeCents)}。"
        return "${period}只记了 ${snapshot.incomeCount} 笔收入，加起来是 ${money(snapshot.incomeCents)}。"
    }
    val count = costs.size
    val largest = costs.maxOf { it.amountCents }
    val rest = snapshot.expenseCents - largest
    if (count == 1) return "${period}只记了一笔支出，花了 ${money(largest)}。"
    if (largest > rest) {
        val other = if (count == 2) "另一笔是 ${money(rest)}" else "比其余 ${count - 1} 笔加起来还多"
        return "${period}最大的一笔花了 ${money(largest)}，$other。"
    }
    val range = snapshot.range
    fun date(day: LocalDate) = when {
        range.start.year != range.end.year -> "${day.year} 年 ${day.monthValue} 月 ${day.dayOfMonth} 日"
        YearMonth.from(range.start) != YearMonth.from(range.end) -> "${day.monthValue} 月 ${day.dayOfMonth} 日"
        else -> "${day.dayOfMonth} 日"
    }
    val days = costs.groupBy(snapshot::dateOf).mapValues { (_, items) -> items.sumOf { it.amountCents } }
        .entries.sortedByDescending { it.value }
    val peak = days.first()
    if (days.size == 1 && range.start != range.end) {
        return "${period}的 $count 笔支出都记在 ${date(peak.key)}，一共花了 ${money(peak.value)}。"
    }
    if (days.size > 1 && peak.value > snapshot.expenseCents - peak.value) {
        return "${period}记下的花费里，光是 ${date(peak.key)}这一天就花了 ${money(peak.value)}，超过了一半。"
    }
    val small = costs.filter { it.amountCents < 2_000L }
    if (small.size >= 3 && small.size > count / 2) {
        return "${period}有 ${small.size} 笔花费不到 20 元，加起来是 ${money(small.sumOf { it.amountCents })}。"
    }
    if (days.size >= 5 && days[1].value > days[2].value && range.start.year == range.end.year) {
        val pair = days.take(2).sortedBy { it.key }
        val total = pair.sumOf { it.value }
        if (total >= snapshot.expenseCents * .4) {
            return "$period，${date(pair[0].key)}和 ${date(pair[1].key)}这两天就花了 ${money(total)}。"
        }
    }
    if (snapshot.options.includeTags) {
        val groups = pdfGroups(snapshot)
        if (groups.size > 1 && groups[0].second > groups[1].second)
            return "${period}花在「${groups[0].first}」上的钱最多，一共是 ${money(groups[0].second)}。"
    }
    val average = pdfAverage(snapshot.expenseCents, count).removeSuffix(".00")
    return "${period}记了 $count 笔支出，平均每笔花了 $average 元。"
}

/** The note follows the final subtotal. It always stays above the footer at y=794. */
internal fun PdfInk.closingNote(value: String, notebook: Boolean) {
    val face = if (notebook) fonts.hand else fonts.sans
    val size = if (notebook) 12.5f else 10.8f
    val color = pdfColor(if (notebook) "183C31" else "162840")
    val measure = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; typeface = face }
    val split = if (measure.measureText(value) > 490f)
        value.indices.filter { value[it] == '，' }.minByOrNull { kotlin.math.abs(it - value.length / 2) }
    else null
    box(36f, 744f, 523f, 39f, pdfColor(if (notebook) "E6EFE4" else "F0F5FC"), if (notebook) 7f else 0f)
    if (!notebook) box(36f, 744f, 3f, 39f, pdfColor("1B4DC8"))
    if (split == null) text(value, 52f, 763.5f, size, color, face, maxWidth = 491f)
    else {
        text(value.take(split + 1), 52f, 756f, size, color, face, maxWidth = 491f)
        text(value.drop(split + 1), 52f, 771f, size, color, face, maxWidth = 491f)
    }
}

package icu.freefeng.singleentry.data

import java.time.YearMonth
import java.time.temporal.ChronoUnit

internal fun pdfPrimaryGroup(entry: LedgerEntry): String =
    if (entry.type == EntryType.INCOME) incomeSourceOf(entry.incomeSource)?.label ?: "其他收入"
    else entry.withMultiExpenseTags().multiExpenseGroupIds().firstOrNull()
        ?.let(::multiExpenseGroupOf)?.label ?: categoryOf(entry.category).label

/** One contribution per transaction, even when several products are tagged together. */
internal fun pdfGroups(snapshot: BillExportSnapshot): List<Pair<String, Long>> {
    if (!snapshot.options.includeTags) return emptyList()
    val flow = if (snapshot.expenseCount == 0) EntryType.INCOME else EntryType.EXPENSE
    val sums = mutableMapOf<String, Long>()
    for (entry in snapshot.entries) {
        if (entry.type != flow || entry.amountCents <= 0L) continue
        val label = pdfPrimaryGroup(entry)
        sums[label] = sums.getOrDefault(label, 0L) + entry.amountCents
    }
    return sums.toList().sortedByDescending { it.second }
}

internal fun groupsWithRemainder(items: List<Pair<String, Long>>, limit: Int): List<Pair<String, Long>> {
    require(limit >= 2)
    if (items.size <= limit) return items
    return items.take(limit - 1) + ("其余分类" to items.drop(limit - 1).sumOf { it.second })
}

internal data class PdfPeriodValue(val label: String, val cents: Long)

/** Never allocate an array for every day of an arbitrary multi-year interval. */
internal fun pdfSeries(snapshot: BillExportSnapshot): List<PdfPeriodValue> {
    val first = snapshot.range.start
    val last = snapshot.range.end
    val monthly = snapshot.calendarDays > 31
    val startMonth = YearMonth.from(first)
    val monthCount = ChronoUnit.MONTHS.between(startMonth, YearMonth.from(last)) + 1
    val rawSize = if (monthly) monthCount else snapshot.calendarDays
    if (rawSize < 1L) return emptyList()
    val stride = if (monthly) (rawSize + 11L) / 12L else 1L
    val values = LongArray(((rawSize + stride - 1) / stride).toInt())
    val flow = if (snapshot.expenseCount > 0) EntryType.EXPENSE else EntryType.INCOME
    for ((day, rows) in snapshot.byDay) {
        val distance = if (monthly) ChronoUnit.MONTHS.between(startMonth, YearMonth.from(day))
            else ChronoUnit.DAYS.between(first, day)
        if (distance !in 0 until rawSize) continue
        val pos = (distance / stride).toInt()
        values[pos] += rows.filter { it.type == flow }.sumOf { it.amountCents }
    }
    return values.mapIndexed { i, cents ->
        val label = when {
            !monthly -> first.plusDays(i.toLong()).dayOfMonth.toString()
            monthCount <= 12 && first.year == last.year -> "${startMonth.plusMonths(i.toLong()).monthValue}月"
            else -> {
                val month = startMonth.plusMonths(i * stride)
                "${month.year % 100}/${month.monthValue}"
            }
        }
        PdfPeriodValue(label, cents)
    }
}

internal fun pdfReportTitle(range: BillExportRange): String = when (range.period) {
    BillExportPeriod.MONTH -> listOf("一", "二", "三", "四", "五", "六", "七", "八", "九", "十", "十一", "十二")[range.start.monthValue - 1] + "月账本"
    BillExportPeriod.YEAR -> "${range.start.year} 年账本"
    BillExportPeriod.CUSTOM -> if (range.start == range.end) "${range.start.monthValue} 月 ${range.start.dayOfMonth} 日" else "这段日子"
}

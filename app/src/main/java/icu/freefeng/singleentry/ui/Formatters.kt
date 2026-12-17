package icu.freefeng.singleentry.ui

import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.LedgerEntry
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

private val moneyFormat = DecimalFormat("#,##0.00")

fun formatMoney(cents: Long): String = moneyFormat.format(cents / 100.0)

internal fun formatRecognizedBillTotals(expenseCents: Long, incomeCents: Long): String =
    "支出 ¥${formatMoney(expenseCents)} · 收入 ¥${formatMoney(incomeCents)}"

/**
 * Formats a signed RMB amount with the currency symbol before the sign.
 *
 * Examples: ￥+10.00, ￥-10.00, ￥0.00. Unsigned amounts should continue to use
 * [formatMoney] so existing labels which do not express income/expense direction
 * are unaffected.
 */
fun formatSignedMoney(cents: Long): String {
    val sign = when {
        cents > 0 -> "+"
        cents < 0 -> "-"
        else -> ""
    }
    val magnitude = BigDecimal.valueOf(cents).abs().movePointLeft(2)
    return "￥$sign${moneyFormat.format(magnitude)}"
}

fun parseCents(value: String): Long? = runCatching {
    BigDecimal(value.trim()).multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP).longValueExact()
}.getOrNull()?.takeIf { it > 0 }

fun dateTitle(timestamp: Long = System.currentTimeMillis()): String =
    SimpleDateFormat("M月d日 EEEE", Locale.CHINA).format(Date(timestamp))

fun shortTime(timestamp: Long): String =
    SimpleDateFormat("HH:mm", Locale.CHINA).format(Date(timestamp))

fun isToday(timestamp: Long): Boolean {
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { timeInMillis = timestamp }
    return now.get(Calendar.ERA) == target.get(Calendar.ERA) &&
        now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
}

fun isSameDay(first: Long, second: Long): Boolean {
    val a = Calendar.getInstance().apply { timeInMillis = first }
    val b = Calendar.getInstance().apply { timeInMillis = second }
    return a.get(Calendar.ERA) == b.get(Calendar.ERA) &&
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
        a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
}

fun isCurrentWeek(timestamp: Long): Boolean {
    val now = Calendar.getInstance().apply { firstDayOfWeek = Calendar.MONDAY }
    val start = (now.clone() as Calendar).apply {
        set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val end = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 7) }
    return timestamp in start.timeInMillis until end.timeInMillis
}

fun isCurrentMonth(timestamp: Long): Boolean {
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { timeInMillis = timestamp }
    return now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
        now.get(Calendar.MONTH) == target.get(Calendar.MONTH)
}

fun currentMonthLabel(): String = SimpleDateFormat("yyyy年 M月", Locale.CHINA).format(Date())

fun fullDayLabel(timestamp: Long): String =
    SimpleDateFormat("yyyy年M月d日 EEEE", Locale.CHINA).format(Date(timestamp))

fun compactDayLabel(timestamp: Long): String =
    SimpleDateFormat("M月d日 EEEE", Locale.CHINA).format(Date(timestamp))

fun relativeDayLabel(timestamp: Long): String {
    val zone = ZoneId.systemDefault()
    val selected = Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()
    val days = ChronoUnit.DAYS.between(LocalDate.now(zone), selected).toInt()
    return when (days) {
        -2 -> "前天"
        -1 -> "昨天"
        0 -> "今天"
        1 -> "明天"
        2 -> "后天"
        in Int.MIN_VALUE..-3 -> "过去"
        else -> "未来"
    }
}

fun monthKey(timestamp: Long): String = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(timestamp))

fun monthBookLabel(key: String): String = key.substringAfter('-').toIntOrNull()?.let { "${it}月" } ?: key

fun monthTitle(key: String): String {
    val parts = key.split('-')
    return if (parts.size == 2) "${parts[0]}年${parts[1].toIntOrNull() ?: parts[1]}月" else key
}

fun dayOfMonthLabel(timestamp: Long): String = SimpleDateFormat("M月d日", Locale.CHINA).format(Date(timestamp))

fun moveDay(timestamp: Long, amount: Int): Long = Calendar.getInstance().run {
    timeInMillis = timestamp
    add(Calendar.DAY_OF_YEAR, amount)
    timeInMillis
}

fun timeOnDay(day: Long): Long {
    val selected = Calendar.getInstance().apply { timeInMillis = day }
    val now = Calendar.getInstance()
    selected.set(Calendar.HOUR_OF_DAY, now.get(Calendar.HOUR_OF_DAY))
    selected.set(Calendar.MINUTE, now.get(Calendar.MINUTE))
    selected.set(Calendar.SECOND, now.get(Calendar.SECOND))
    return selected.timeInMillis
}

/**
 * Keeps each day's fixed note visible first, followed by income and expenses.
 * Entries within the same section keep
 * the familiar newest-first ordering.
 */
fun orderDailyLedgerEntries(entries: List<LedgerEntry>): List<LedgerEntry> =
    entries.sortedWith(
        compareBy<LedgerEntry> {
            when (it.type) {
                EntryType.NOTE -> 0
                EntryType.INCOME -> 1
                EntryType.EXPENSE -> 2
            }
        }.thenByDescending { it.timestamp }
    )

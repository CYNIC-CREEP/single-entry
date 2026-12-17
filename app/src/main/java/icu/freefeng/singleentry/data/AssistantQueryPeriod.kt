package icu.freefeng.singleentry.data

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters
import java.time.DayOfWeek
import java.text.Normalizer

internal data class AssistantQueryPeriod(
    val start: LocalDate?,
    val end: LocalDate,
    val label: String,
    val explicit: Boolean = true,
    val error: String? = null
)

internal val assistantRollingPeriodExpression =
    Regex("""(?:最近|近|过去)(?:(\d+|[一二两三四五六七八九十])个?(天|周|星期|月|年)|半年)""")

internal fun assistantQueryPeriod(question: String, today: LocalDate): AssistantQueryPeriod {
    val text = Normalizer.normalize(question, Normalizer.Form.NFKC)
    fun period(start: LocalDate?, end: LocalDate, label: String) =
        if (start != null && end < start) AssistantQueryPeriod(null, today, "日期待确认", error = "起止日期倒置，请明确日期范围。")
        else AssistantQueryPeriod(start, end, label)
    fun invalid() = AssistantQueryPeriod(null, today, "日期待确认", error = "日期无法识别，请使用有效的年月日或明确起止日期。")
    val dates = Regex("""(\d{4})[-/.](\d{1,2})[-/.](\d{1,2})|(?:(\d{4})年)?(\d{1,2})月(\d{1,2})日""").findAll(text).toList()
    if (dates.isNotEmpty()) {
        if (dates.size > 2 || dates.size == 2 && !Regex("""至|到|~|—|\s-\s""").containsMatchIn(text)) return invalid()
        val parsed = dates.map { match ->
            val g = match.groupValues
            runCatching {
                if (g[1].isNotBlank()) LocalDate.of(g[1].toInt(), g[2].toInt(), g[3].toInt())
                else LocalDate.of(g[4].toIntOrNull() ?: today.year, g[5].toInt(), g[6].toInt())
            }.getOrNull() ?: return invalid()
        }
        return when {
            parsed.size >= 2 -> period(parsed.first(), parsed[1], "指定日期范围")
            text.contains("截至") || text.contains("截止") -> period(null, parsed.first(), "截至指定日期")
            text.contains("至今") || text.contains("到今天") -> period(parsed.first(), today, "指定日期至今")
            else -> period(parsed.first(), parsed.first(), "指定日期")
        }
    }
    fun count(value: String): Long? = value.toLongOrNull() ?: when (value) {
        "一" -> 1L; "二", "两" -> 2L; "三" -> 3L; "四" -> 4L; "五" -> 5L
        "六" -> 6L; "七" -> 7L; "八" -> 8L; "九" -> 9L; "十" -> 10L; else -> null
    }
    val recent = assistantRollingPeriodExpression.find(text)
    if (recent != null) {
        if (recent.value.endsWith("半年")) return period(today.minusDays(179), today, "近180天（含今天）")
        val amount = count(recent.groupValues[1])?.takeIf { it in 1..1200 } ?: return invalid()
        val days = amount * when (recent.groupValues[2]) { "周", "星期" -> 7; "月" -> 30; "年" -> 365; else -> 1 }
        if (days > 36_600) return invalid()
        return period(today.minusDays(days - 1), today, "近${days}天（含今天）")
    }
    val month = YearMonth.from(today)
    fun monthly(value: YearMonth, label: String) = period(value.atDay(1), value.atEndOfMonth(), label)
    when {
        text.contains("上上月") -> return monthly(month.minusMonths(2), "上上月")
        text.contains("上个月") || text.contains("上月") -> return monthly(month.minusMonths(1), "上月")
        text.contains("本月") || text.contains("这个月") -> return monthly(month, "本月")
        text.contains("前天") -> return period(today.minusDays(2), today.minusDays(2), "前天")
        text.contains("昨天") -> return period(today.minusDays(1), today.minusDays(1), "昨天")
        text.contains("今天") || text.contains("今日") -> return period(today, today, "今天")
    }
    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    when {
        text.contains("上周") || text.contains("上星期") -> return period(monday.minusWeeks(1), monday.minusDays(1), "上周")
        text.contains("本周") || text.contains("这周") -> return period(monday, monday.plusDays(6), "本周")
    }
    // Numeric month-only expressions need a year separator or a Chinese 月 suffix.
    val monthMatches = Regex("""(?:(\d{4})[-年])?(\d{1,2})月|(\d{4})-(\d{2})(?![-\d])""").findAll(text).toList()
    if (monthMatches.isNotEmpty()) {
        if (monthMatches.size > 2 || monthMatches.size == 2 && !Regex("""至|到|~|—|\s-\s""").containsMatchIn(text)) return invalid()
        val values = monthMatches.map { match ->
            val g = match.groupValues
            val relativeYear = when { text.contains("去年") -> today.year - 1; text.contains("前年") -> today.year - 2; else -> today.year }
            runCatching {
                YearMonth.of(g[1].toIntOrNull() ?: g[3].toIntOrNull() ?: relativeYear,
                    g[2].toIntOrNull() ?: g[4].toInt())
            }.getOrNull() ?: return invalid()
        }
        if (text.contains("旬")) return invalid()
        return period(values.first().atDay(1), values.last().atEndOfMonth(), if (values.size == 1) "指定月份" else "指定月份范围")
    }
    val year = Regex("""(\d{4})年""").find(text)?.groupValues?.get(1)?.toIntOrNull() ?: when {
        text.contains("去年") -> today.year - 1
        text.contains("前年") -> today.year - 2
        text.contains("今年") || text.contains("本年") -> today.year
        else -> null
    }
    if (year != null) return runCatching { period(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31), "指定年度") }.getOrElse { invalid() }
    // A recent-order request is not a rolling date range. Explicit months/years
    // above still take precedence, and unsupported ranges must not become all history.
    if (Regex("季度|工作日|周末|旬|(?:最近|近|过去|最新|最后)(?:的)?(?:\\d+|[一二两三四五六七八九十几半]+)个?(?:天|日|周|星期|月|年)")
            .containsMatchIn(text)) return invalid()
    if (Regex("最近|最新|最后").containsMatchIn(text)) {
        return AssistantQueryPeriod(null, today, "最近记录", explicit = false)
    }
    if (Regex("""最近|过去|季度|工作日|周末|\d+[/月]\d+""").containsMatchIn(text)) return invalid()
    return AssistantQueryPeriod(null, today, "全部历史", explicit = false)
}

package icu.freefeng.singleentry.data

import java.security.MessageDigest
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class ClipboardExpenseSuggestion(
    val title: String,
    val amountCents: Long,
    val fingerprint: String,
    val date: LocalDate? = null,
)

object ClipboardExpenseParser {
    private val amountPattern = Regex("(?<![\\d.])(?:[¥￥]\\s*)?(\\d{1,8}(?:\\.\\d{1,2})?)\\s*(?:元)?(?![\\d.])")
    private val amountOnlyPattern = Regex("^\\s*(?:[¥￥]\\s*)?\\d{1,8}(?:\\.\\d{1,2})?\\s*(?:元)?\\s*$")
    private val blockedWords = Regex("收入|当日|合计|结余|余额|星期|周[一二三四五六日天]|\\d{1,4}年|\\d{1,2}月|\\d{1,2}[日号]")
    private const val DATE = """(?:\d{4}-\d{1,2}-\d{1,2}|\d{4}/\d{1,2}/\d{1,2}|\d{4}\.\d{1,2}\.\d{1,2}|(?:\d{4}年\s*)?\d{1,2}月\s*\d{1,2}[日号]|\d{1,2}/\d{1,2}(?=$|[\s:：)）\]】])|今天|昨天|前天)"""
    private val leadingDate = Regex("""^[\[【(（]?($DATE)(?![\d./-])[\]】)）]?\s*[:：]?\s*""")
    private val trailingDate = Regex("""(?:\s+|[\[【(（])\s*($DATE)\s*[\]】)）]?$""")
    private val dateFieldSeparator = Regex("""[-./年月\s]+""")
    private val whitespace = Regex("\\s+")
    private val titleEdges = Regex("^[\\s\\-—•*·]+|[\\s\\-—•*·]+$")
    private val leadingExpenseWord = Regex("^(?:消费|支出|花费)[:：]?\\s*")
    private val trailingExpenseWord = Regex("\\s*(?:消费|支出|花费)$")

    fun parse(raw: String): ClipboardExpenseSuggestion? = parseAll(raw).singleOrNull()

    fun parseAll(
        raw: String,
        entryLimit: Int? = DEFAULT_CLIPBOARD_ENTRY_LIMIT,
        useEntryDates: Boolean = true,
        separators: String = DEFAULT_CLIPBOARD_SEPARATORS,
        today: LocalDate = LocalDate.now(),
        copiedAtMillis: Long = 0L,
    ): List<ClipboardExpenseSuggestion> {
        val text = raw.replace("\r\n", "\n").replace('\r', '\n').trim()
        if (text.isBlank()) return emptyList()

        val delimiter = normalizeClipboardSeparators(separators).flatMap { c ->
            when (c) {
                '+', '＋' -> listOf('+', '＋')
                ',', '，' -> listOf(',', '，')
                ';', '；' -> listOf(';', '；')
                '|', '｜' -> listOf('|', '｜')
                else -> listOf(c)
            }
        }.distinct().toCharArray()
        // Reopening the app with the same clip should stay quiet. A new copy of identical text is a new bill.
        val batchFingerprint = fingerprint(if (copiedAtMillis > 0) "$copiedAtMillis\u0000$text" else text)
        val suggestions = mutableListOf<ClipboardExpenseSuggestion>()
        var headingDate: LocalDate? = null
        var waitingForDatedEntry = false
        var pendingTitle: Pair<String, LocalDate?>? = null

        for (line in text.lineSequence().map(String::trim).filter(String::isNotBlank)) {
            val parts = if (delimiter.isEmpty()) listOf(line) else line.split(*delimiter).map(String::trim)
            if (parts.any(String::isBlank)) return emptyList()
            var lineDate = headingDate
            for (part in parts) {
                val prefix = leadingDate.find(part)
                val suffix = if (prefix == null) trailingDate.find(part) else null
                val dateMatch = prefix ?: suffix
                val body = if (dateMatch == null) part else part.removeRange(dateMatch.range).trim()
                val markedDate = if (dateMatch == null) null else {
                    val date = dateFromLabel(dateMatch.groupValues[1], today) ?: return emptyList()
                    if (useEntryDates && date > today) return emptyList()
                    date
                }
                if (body.isEmpty()) {
                    if (pendingTitle != null || waitingForDatedEntry || markedDate == null) return emptyList()
                    lineDate = markedDate
                    if (parts.size == 1) headingDate = markedDate
                    waitingForDatedEntry = true
                    continue
                }
                if (prefix != null) lineDate = markedDate
                val date = markedDate ?: lineDate
                val prepended = pendingTitle
                if (prepended != null &&
                    (parts.size != 1 || !amountOnlyPattern.matches(body) || markedDate != null)
                ) return emptyList()
                if (prepended == null && parts.size == 1 && amountPattern.find(body) == null && body.length <= 30) {
                    pendingTitle = body to date
                    continue
                }

                val itemText = if (prepended == null) body else "${prepended.first} $body"
                val itemDate = (if (prepended == null) date else prepended.second).takeIf { useEntryDates }
                val item = parseCompact(itemText, batchFingerprint, itemDate) ?: return emptyList()
                suggestions += item
                if (entryLimit != null && suggestions.size > entryLimit) return emptyList()
                pendingTitle = null
                waitingForDatedEntry = false
            }
        }
        return suggestions.takeIf { pendingTitle == null && !waitingForDatedEntry }.orEmpty()
    }

    private fun dateFromLabel(text: String, today: LocalDate): LocalDate? {
        val relative = when (text) {
            "今天" -> today
            "昨天" -> today.minusDays(1)
            "前天" -> today.minusDays(2)
            else -> null
        }
        if (relative != null) return relative
        val fields = text.trimEnd('日', '号').split(dateFieldSeparator).map { it.toIntOrNull() ?: return null }
        return try {
            val year = if (fields.size == 3) fields[0] else today.year
            if (year !in 1..9999) return null
            LocalDate.of(year, fields[fields.size - 2], fields.last())
        } catch (_: DateTimeException) {
            null
        }
    }

    private fun parseCompact(raw: String, fingerprint: String, date: LocalDate?): ClipboardExpenseSuggestion? {
        val compact = raw.replace(whitespace, " ").trim()
        if (compact.length > 80 || '+' in compact || '＋' in compact || '=' in compact || blockedWords.containsMatchIn(compact)) {
            return null
        }
        val amounts = amountPattern.findAll(compact).take(2).toList()
        if (amounts.size != 1) return null
        val match = amounts.single()
        val amount = match.groupValues[1].toBigDecimalOrNull() ?: return null
        val cents = runCatching { amount.movePointRight(2).longValueExact() }.getOrNull() ?: return null
        if (cents <= 0 || cents > 100_000_000_00L) return null

        val title = compact.removeRange(match.range)
            .replace(titleEdges, "")
            .replace(leadingExpenseWord, "")
            .replace(trailingExpenseWord, "")
            .trim(' ', '：', ':', '，', ',')
        if (title.length !in 1..30 || title.none { it.isLetterOrDigit() }) return null

        return ClipboardExpenseSuggestion(title, cents, fingerprint, date)
    }

    private fun fingerprint(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }
}

internal fun clipboardExpenseTimestamp(
    date: LocalDate?,
    defaultTimestamp: Long,
    index: Int,
    zone: ZoneId = ZoneId.systemDefault(),
): Long {
    val default = Instant.ofEpochMilli(defaultTimestamp).atZone(zone)
    val day = date ?: default.toLocalDate()
    val time = if (day == default.toLocalDate()) defaultTimestamp
        else day.atTime(default.toLocalTime()).atZone(zone).toInstant().toEpochMilli()
    return (time - index).coerceAtLeast(day.atStartOfDay(zone).toInstant().toEpochMilli())
}

package icu.freefeng.singleentry.data

import java.security.MessageDigest

data class ClipboardExpenseSuggestion(
    val title: String,
    val amountCents: Long,
    val fingerprint: String
)

object ClipboardExpenseParser {
    private val amountPattern = Regex("(?<![\\d.])(?:[¥￥]\\s*)?(\\d{1,8}(?:\\.\\d{1,2})?)\\s*(?:元)?(?![\\d.])")
    private val amountOnlyPattern = Regex("^\\s*(?:[¥￥]\\s*)?\\d{1,8}(?:\\.\\d{1,2})?\\s*(?:元)?\\s*$")
    private val blockedWords = Regex("收入|当日|合计|结余|余额|星期|周[一二三四五六日天]|\\d{1,4}年|\\d{1,2}月|\\d{1,2}日")

    fun parse(raw: String): ClipboardExpenseSuggestion? = parseAll(raw).singleOrNull()

    fun parseAll(raw: String): List<ClipboardExpenseSuggestion> {
        val normalized = raw.replace("\r\n", "\n").replace('\r', '\n').trim()
        if (normalized.isBlank()) return emptyList()
        val nonBlankLines = normalized.lineSequence().map(String::trim).filter(String::isNotBlank).toList()
        if (nonBlankLines.isEmpty() || nonBlankLines.size > 4) return emptyList()

        val batchFingerprint = fingerprint(normalized)
        if (nonBlankLines.size == 1) {
            return listOfNotNull(parseCompact(nonBlankLines.single(), batchFingerprint))
        }
        if (
            nonBlankLines.size == 2 &&
            amountPattern.find(nonBlankLines.first()) == null &&
            amountOnlyPattern.matches(nonBlankLines.last())
        ) {
            return listOfNotNull(parseCompact(nonBlankLines.joinToString(" "), batchFingerprint))
        }
        return nonBlankLines.map { line ->
            parseCompact(line, batchFingerprint) ?: return emptyList()
        }
    }

    private fun parseCompact(raw: String, fingerprint: String): ClipboardExpenseSuggestion? {
        val compact = raw.replace(Regex("\\s+"), " ").trim()
        if (compact.length > 80 || '+' in compact || '=' in compact || blockedWords.containsMatchIn(compact)) return null

        val amounts = amountPattern.findAll(compact).toList()
        if (amounts.size != 1) return null
        val match = amounts.single()
        val amount = match.groupValues[1].toBigDecimalOrNull() ?: return null
        val cents = runCatching { amount.movePointRight(2).longValueExact() }.getOrNull() ?: return null
        if (cents <= 0 || cents > 100_000_000_00L) return null

        val title = compact.removeRange(match.range)
            .replace(Regex("^[\\s\\-—•*·]+|[\\s\\-—•*·]+$"), "")
            .replace(Regex("^(?:消费|支出|花费)[:：]?\\s*"), "")
            .replace(Regex("\\s*(?:消费|支出|花费)$"), "")
            .trim(' ', '：', ':', '，', ',')
        if (title.length !in 1..30 || title.none { it.isLetterOrDigit() }) return null

        return ClipboardExpenseSuggestion(title, cents, fingerprint)
    }

    private fun fingerprint(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }
}

package icu.freefeng.singleentry.data

import java.text.Normalizer

/** An explicit editor suggestion, never an automatic change to a draft. */
internal data class InlineTitleAmount(
    val sourceTitle: String,
    val title: String,
    val amountText: String,
    val amountCents: Long
)

private val trailingTitleAmount = Regex(
    """([¥￥]?\s*)(?<![0-9０-９.,，．])([0-9０-９][0-9０-９,，]*(?:[.．][0-9０-９]{1,2})?)\s*(元|块(?:钱)?|(?i:CNY|RMB))?\s*$"""
)
private val validTitleAmount = Regex("""(?:\d{1,8}|\d{1,3}(?:,\d{3})+)(?:\.\d{1,2})?""")

/** Only a positive trailing RMB amount is offered; identifiers and quantities stay intact. */
internal fun findInlineTitleAmount(raw: String): InlineTitleAmount? {
    val match = trailingTitleAmount.find(raw) ?: return null
    val prefix = raw.substring(0, match.range.first)
    val title = prefix.trim()
    if (title.isEmpty() || title.none(Char::isLetter)) return null
    // Do not reinterpret negative amounts, date/time separators or other currencies as RMB.
    if (title.last() in ".,，．-−－+＋/:：$€£") return null
    val explicitCurrency = match.groupValues[1].any { it == '¥' || it == '￥' } ||
        match.groupValues[3].isNotBlank()
    val separated = prefix.lastOrNull()?.isWhitespace() == true || match.groupValues[1].isNotEmpty()
    if (!explicitCurrency && !separated && title.last() in 'A'..'Z') return null
    if (!explicitCurrency && !separated && title.last() in 'a'..'z') return null

    val token = Normalizer.normalize(match.groupValues[2], Normalizer.Form.NFKC)
    if (!validTitleAmount.matches(token)) return null
    val amount = token.replace(",", "").toBigDecimalOrNull() ?: return null
    val cents = runCatching { amount.movePointRight(2).longValueExact() }.getOrNull() ?: return null
    if (cents !in 1L..9_999_999_999L) return null
    val amountText = amount.toPlainString()
    if (!amountText.matches(Regex("""\d{1,8}(?:\.\d{1,2})?"""))) return null
    return InlineTitleAmount(raw, title, amountText, cents)
}

/** A populated, different amount must never be silently overwritten. */
internal fun inlineAmountNeedsConfirmation(currentAmount: String, candidate: InlineTitleAmount): Boolean {
    if (currentAmount.isBlank()) return false
    val currentCents = runCatching {
        currentAmount.trim().toBigDecimal().movePointRight(2).longValueExact()
    }.getOrNull()
    return currentCents != candidate.amountCents
}

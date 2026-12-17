package icu.freefeng.singleentry.data

private val productSeparator = Regex("[,，、;；+＋\\n]+")

/** A prepared dish or service may mask its ingredients, but never the next listed purchase. */
internal fun matchingExpenseLeaves(text: String): List<String> =
    text.split(productSeparator).flatMap { item -> classifyMultiExpenseLeaves(item) }.distinct()

/** A row already saved in single mode keeps its matching choice when scanned again. */
internal fun selectExpenseTags(
    candidates: List<String>,
    allowMultiple: Boolean,
    savedPrimary: String? = null,
): List<String> {
    if (candidates.size <= 1) return candidates
    val current = savedPrimary?.takeIf { it in candidates }
    if (!allowMultiple) return listOf(current ?: candidates.random())
    return if (current == null || candidates.first() == current) candidates else listOf(current) + (candidates - current)
}

internal fun LedgerEntry.withExpenseTags(tags: List<String>): LedgerEntry {
    val primary = tags.firstOrNull() ?: return this
    return copy(category = primary, multiLevelCategory = primary, multiLevelCategories = tags)
}

package icu.freefeng.singleentry.data

import java.text.Normalizer
import java.util.Locale

/** A leaf keeps its parent even when two groups use the same display name. */
internal data class ExpenseTagChoice(
    val group: MultiExpenseGroup,
    val item: MultiExpenseItem?,
    val hidden: Boolean
) {
    val id = item?.id ?: multiExpenseGroupCategory(group.id)
    val label = item?.label ?: group.label
}

private fun String.searchKey(): String =
    Normalizer.normalize(this, Normalizer.Form.NFKC).filterNot(Char::isWhitespace).lowercase(Locale.ROOT)

/** Prepared only when the picker opens search. Typing reuses the normalized catalog. */
internal class ExpenseTagSearch(preferences: AppPreferences) {
    private class Entry(val choice: ExpenseTagChoice) {
        val name = choice.label.searchKey()
        val aliases = choice.item?.keywords.orEmpty().map { it.searchKey() }

        fun rank(key: String): Int? = when {
            name == key -> 0
            name.startsWith(key) -> 1
            key in name -> 2
            key in aliases -> 3
            aliases.any { key in it } -> 4
            else -> null
        }
    }

    private val entries = buildList {
        for (group in orderedMultiExpenseGroups(preferences)) {
            val hidden = group.id in preferences.hiddenMultiExpenseGroups
            add(Entry(ExpenseTagChoice(group, null, hidden)))
            for (item in orderedMultiExpenseItems(group, preferences)) {
                add(Entry(ExpenseTagChoice(group, item, hidden || item.id in preferences.hiddenMultiExpenseItems)))
            }
        }
    }

    fun find(query: String): List<ExpenseTagChoice> {
        val key = query.searchKey()
        if (key.isEmpty()) return entries.map { it.choice }.filterNot { it.hidden }.sortedBy { it.item != null }
        // Hidden tags are still discoverable by an explicit query, without changing visibility.
        return entries.mapNotNull { entry -> entry.rank(key)?.let { it to entry.choice } }
            .sortedBy { it.first }
            .map { it.second }
    }
}

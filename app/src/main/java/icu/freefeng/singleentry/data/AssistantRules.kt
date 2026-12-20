package icu.freefeng.singleentry.data

import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal const val RULE_TAG_SEPARATOR = "\u001F"
private val ruleSpaces = Regex("\\s+")

internal fun normalizedRuleTitle(title: String) = title.trim().lowercase(Locale.ROOT).replace(ruleSpaces, " ")

internal fun legacyRuleTag(category: String): String =
    if (isMultiExpenseCategory(category)) canonicalMultiExpenseCategory(category) else singleCategoryToMultiExpense(category)

internal fun expenseRuleTags(value: String?): List<String> = value.orEmpty().split(RULE_TAG_SEPARATOR)
    .filter(String::isNotBlank).map(::canonicalMultiExpenseCategory).filter(::isMultiExpenseCategory).distinct()

internal fun ruleTagLabel(type: EntryType, id: String): String {
    if (type == EntryType.INCOME) return incomeSourceOf(id)?.label ?: "旧收入来源"
    val item = multiExpenseItemOf(id)
    val group = (item?.groupId ?: multiExpenseGroupIdOfCategory(id))?.let(::multiExpenseGroupOf)
    return if (item != null) "${group?.label} / ${item.label}" else group?.label ?: "旧标签"
}

internal data class AssistantRule(
    val type: EntryType,
    val title: String,
    val tags: List<String>,
    val learned: Boolean,
    val revision: Long
) {
    val key get() = type to title
    val labels = tags.joinToString("、") { ruleTagLabel(type, it) }

    fun matches(query: String): Boolean {
        val search = normalizedRuleTitle(query)
        return search in title || labels.contains(search, ignoreCase = true)
    }
}

/** Uses the same maps and lock as EntryRuleMemory. Only the current process may undo changes. */
internal class AssistantRules(
    private val exact: MutableMap<String, String>,
    private val learned: MutableMap<String, String>,
    private val legacy: MutableMap<String, String>,
    private val income: MutableMap<String, String>
) {
    private val revision = MutableStateFlow(0L)
    val changes = revision.asStateFlow()
    private val modified = mutableMapOf<Pair<EntryType, String>, Long>()

    fun changed(key: Pair<EntryType, String>): Long {
        val next = revision.value + 1
        modified[key] = next
        revision.value = next
        return next
    }

    fun unchanged(key: Pair<EntryType, String>, version: Long?) = version != null && modified[key] == version

    private fun current(key: Pair<EntryType, String>): AssistantRule? {
        val (type, title) = key
        val tags = when (type) {
            EntryType.INCOME -> listOf(canonicalIncomeSource(income[title]) ?: return null)
            EntryType.EXPENSE -> expenseRuleTags(exact[title] ?: learned[title]).ifEmpty {
                listOf(legacy[title]?.let(::legacyRuleTag) ?: return null)
            }
            EntryType.NOTE -> return null
        }
        return AssistantRule(type, title, tags, type == EntryType.EXPENSE && title !in exact, modified[key] ?: 0L)
    }

    fun all(): List<AssistantRule> = buildList<AssistantRule> {
        (exact.keys + learned.keys + legacy.keys).forEach { current(EntryType.EXPENSE to it)?.let(::add) }
        income.keys.forEach { current(EntryType.INCOME to it)?.let(::add) }
    }.sortedWith(compareBy<AssistantRule> { it.learned }.thenByDescending { it.revision }.thenBy { it.title })

    fun save(previous: AssistantRule?, type: EntryType, title: String, tags: List<String>): Boolean {
        val name = normalizedRuleTitle(title)
        val key = type to name
        if (name.isEmpty() || tags.isEmpty() || type == EntryType.NOTE) return false
        if (previous != null && (type != previous.type || current(previous.key) != previous)) return false
        if (key != previous?.key && current(key) != null) return false
        val encoded = if (type == EntryType.INCOME) {
            incomeSourceOf(tags.singleOrNull())?.value ?: return false
        } else {
            val normalized = tags.map(::canonicalMultiExpenseCategory).distinct()
            if (normalized.any { multiExpenseItemOf(it) == null && !isMultiExpenseGroupCategory(it) }) return false
            normalized.joinToString(RULE_TAG_SEPARATOR)
        }
        if (previous != null && previous.key != key) remove(previous)
        (if (type == EntryType.INCOME) income else exact)[name] = encoded
        changed(key)
        return true
    }

    fun remove(rule: AssistantRule): Boolean {
        if (current(rule.key) != rule) return false
        if (rule.type == EntryType.INCOME) {
            income.remove(rule.title)
        } else {
            // Removing a rule must not uncover a stale fallback for the same title.
            exact.remove(rule.title)
            learned.remove(rule.title)
            legacy.remove(rule.title)
        }
        changed(rule.key)
        return true
    }
}

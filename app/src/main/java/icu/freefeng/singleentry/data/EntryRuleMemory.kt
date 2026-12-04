package icu.freefeng.singleentry.data

import android.content.Context
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Locale

private fun legacyRuleTag(category: String): String =
    if (isMultiExpenseCategory(category)) canonicalMultiExpenseCategory(category) else singleCategoryToMultiExpense(category)

internal fun matchesLegacyManualExpenseTag(entry: LedgerEntry, rememberedCategory: String?): Boolean {
    val category = entry.singleLevelCategory?.takeIf(String::isNotBlank)
        ?: rememberedCategory?.takeIf(String::isNotBlank)
        ?: return false
    return legacyRuleTag(category) in entry.multiLevelCategories
}

/**
 * Remembers the user's exact-title corrections.
 *
 * This deliberately runs before the broad keyword classifier: an explicit
 * correction such as "榴莲饼 → 餐食" should always beat a generic rule the
 * next time the same title is entered.
 */
class EntryRuleMemory(context: Context) {
    private val preferences = context.getSharedPreferences("entry_rule_memory", Context.MODE_PRIVATE)
    private val lock = Any()
    private val expenseRuleCache = readMap(EXPENSE_RULES).toMutableMap()
    private val multiExpenseRuleCache = readMap(MULTI_EXPENSE_RULES).toMutableMap()
    private val incomeRuleCache = readMap(INCOME_RULES).toMutableMap()
    private val manualCategoryIds = preferences.getStringSet(MANUAL_CATEGORY_IDS, emptySet()).orEmpty().toMutableSet()
    private val manualMultiCategoryIds = preferences.getStringSet(MANUAL_MULTI_CATEGORY_IDS, emptySet()).orEmpty().toMutableSet()
    private val manualPlaceIds = preferences.getStringSet(MANUAL_PLACE_IDS, emptySet()).orEmpty().toMutableSet()
    private val dismissedTagRecognitionProposals = preferences
        .getStringSet(DISMISSED_TAG_RECOGNITION_PROPOSALS, emptySet())
        .orEmpty()
        .toMutableSet()

    fun incomeSource(title: String): String? = synchronized(lock) {
        canonicalIncomeSource(incomeRuleCache[normalize(title)]?.takeIf(String::isNotBlank))
    }

    fun multiExpenseCategories(title: String): List<String> = synchronized(lock) {
        val key = normalize(title)
        multiExpenseRuleCache[key]
            .orEmpty()
            .split(MULTI_CATEGORY_SEPARATOR)
            .filter(String::isNotBlank)
            .map(::canonicalMultiExpenseCategory)
            .filter(::isMultiExpenseCategory)
            .distinct()
            .ifEmpty { listOfNotNull(expenseRuleCache[key]?.let(::legacyRuleTag)) }
    }

    fun rememberMultiExpense(title: String, categories: List<String>) {
        val normalized = categories
            .filter(String::isNotBlank)
            .map(::canonicalMultiExpenseCategory)
            .distinct()
        if (title.isBlank() || normalized.isEmpty()) return
        writeRule(
            MULTI_EXPENSE_RULES,
            multiExpenseRuleCache,
            title,
            normalized.joinToString(MULTI_CATEGORY_SEPARATOR)
        )
    }

    fun rememberIncome(title: String, source: String) {
        if (title.isBlank() || source.isBlank()) return
        writeRule(INCOME_RULES, incomeRuleCache, title, canonicalIncomeSource(source) ?: source)
    }

    fun markManualMultiCategory(entryId: Long) {
        if (entryId <= 0) return
        synchronized(lock) {
            manualMultiCategoryIds += entryId.toString()
            preferences.edit().putStringSet(MANUAL_MULTI_CATEGORY_IDS, manualMultiCategoryIds.toSet()).apply()
        }
    }

    fun isManualMultiCategory(entry: LedgerEntry): Boolean = entry.id > 0 && synchronized(lock) {
        val id = entry.id.toString()
        id in manualMultiCategoryIds ||
            id in manualCategoryIds && matchesLegacyManualExpenseTag(entry, expenseRuleCache[normalize(entry.title)])
    }

    fun markManualPlace(entryId: Long) {
        if (entryId <= 0) return
        synchronized(lock) {
            manualPlaceIds += entryId.toString()
            preferences.edit().putStringSet(MANUAL_PLACE_IDS, manualPlaceIds.toSet()).apply()
        }
    }

    fun isManualPlace(entryId: Long): Boolean = entryId > 0 && synchronized(lock) {
        entryId.toString() in manualPlaceIds
    }

    /**
     * Keeps a rejected automatic-tag proposal out of later one-click scans.
     *
     * The key includes the ledger row, current contents and
     * complete candidate set. Editing the bill or receiving a genuinely new
     * suggestion can therefore surface a fresh proposal later.
     */
    fun dismissTagRecognitionProposal(
        entry: LedgerEntry,
        candidateCategories: List<String>
    ) {
        if (entry.id <= 0 || candidateCategories.none(String::isNotBlank)) return
        synchronized(lock) {
            val changed = dismissedTagRecognitionProposals.add(
                tagRecognitionProposalKey(entry, candidateCategories)
            )
            if (changed) {
                preferences.edit()
                    .putStringSet(
                        DISMISSED_TAG_RECOGNITION_PROPOSALS,
                        dismissedTagRecognitionProposals.toSet()
                    )
                    .apply()
            }
        }
    }

    fun isTagRecognitionProposalDismissed(
        entry: LedgerEntry,
        candidateCategories: List<String>
    ): Boolean =
        entry.id > 0 && candidateCategories.any(String::isNotBlank) && synchronized(lock) {
            tagRecognitionProposalKey(entry, candidateCategories) in dismissedTagRecognitionProposals
        }

    private fun writeRule(key: String, cache: MutableMap<String, String>, title: String, value: String) {
        synchronized(lock) {
            cache[normalize(title)] = value
            preferences.edit().putString(key, JSONObject(cache as Map<*, *>).toString()).apply()
        }
    }

    private fun readMap(key: String): Map<String, String> = runCatching {
        val json = JSONObject(preferences.getString(key, null).orEmpty())
        buildMap {
            json.keys().forEach { name ->
                json.optString(name).takeIf(String::isNotBlank)?.let { put(name, it) }
            }
        }
    }.getOrElse { emptyMap() }

    private fun normalize(title: String): String = title
        .trim()
        .lowercase(Locale.ROOT)
        .replace(Regex("\\s+"), " ")

    private companion object {
        const val EXPENSE_RULES = "expense_rules"
        const val MULTI_EXPENSE_RULES = "multi_expense_rules"
        const val INCOME_RULES = "income_rules"
        const val MANUAL_CATEGORY_IDS = "manual_category_ids"
        const val MANUAL_MULTI_CATEGORY_IDS = "manual_multi_category_ids"
        const val MANUAL_PLACE_IDS = "manual_place_ids"
        const val DISMISSED_TAG_RECOGNITION_PROPOSALS = "dismissed_tag_recognition_proposals"
        const val MULTI_CATEGORY_SEPARATOR = "\u001F"
    }
}

internal fun tagRecognitionProposalKey(
    entry: LedgerEntry,
    candidateCategories: List<String>
): String {
    val candidates = candidateCategories.asSequence()
        .map(String::trim)
        .filter(String::isNotBlank)
        .map(::canonicalMultiExpenseCategory)
        .distinct()
        .sorted()
        .joinToString("\u001F")
    val identity = listOf(
        normalizeRecognitionFingerprintText(entry.title),
        normalizeRecognitionFingerprintText(entry.note),
        canonicalMultiExpenseCategory(entry.category.trim())
    ).joinToString("\u001F")
    val fingerprint = MessageDigest.getInstance("SHA-256")
        .digest(identity.toByteArray(Charsets.UTF_8))
        .joinToString("") { byte -> String.format(Locale.ROOT, "%02x", byte.toInt() and 0xff) }
    return buildString {
        append("v2\u001F")
        append(entry.id)
        append('\u001F')
        append("multi")
        append('\u001F')
        append(fingerprint)
        append('\u001F')
        append(candidates)
    }
}

private fun normalizeRecognitionFingerprintText(value: String): String = value
    .trim()
    .lowercase(Locale.ROOT)
    .replace(Regex("\\s+"), " ")

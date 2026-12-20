package icu.freefeng.singleentry.data

import android.content.Context
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Locale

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
    private val exactExpenseRules = readMap(EXACT_EXPENSE_RULES).toMutableMap()
    private val incomeRuleCache = readMap(INCOME_RULES).toMutableMap()
    private val rules = AssistantRules(exactExpenseRules, multiExpenseRuleCache, expenseRuleCache, incomeRuleCache)
    internal val ruleChanges get() = rules.changes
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
        expenseRuleTags(exactExpenseRules[key] ?: multiExpenseRuleCache[key])
            .ifEmpty { listOfNotNull(expenseRuleCache[key]?.let(::legacyRuleTag)) }
    }

    fun rememberMultiExpense(title: String, categories: List<String>) {
        val normalized = categories
            .filter(String::isNotBlank)
            .map(::canonicalMultiExpenseCategory)
            .distinct()
        if (title.isBlank() || normalized.isEmpty()) return
        synchronized(lock) {
            val key = normalize(title)
            val editor = preferences.edit()
            if (exactExpenseRules.remove(key) != null)
                editor.putString(EXACT_EXPENSE_RULES, JSONObject(exactExpenseRules as Map<*, *>).toString())
            multiExpenseRuleCache[key] = normalized.joinToString(RULE_TAG_SEPARATOR)
            editor.putString(MULTI_EXPENSE_RULES, JSONObject(multiExpenseRuleCache as Map<*, *>).toString()).apply()
            rules.changed(EntryType.EXPENSE to key)
        }
    }

    fun rememberIncome(title: String, source: String) {
        if (title.isBlank() || source.isBlank()) return
        synchronized(lock) {
            val key = normalize(title)
            incomeRuleCache[key] = canonicalIncomeSource(source) ?: source
            preferences.edit().putString(INCOME_RULES, JSONObject(incomeRuleCache as Map<*, *>).toString()).apply()
            rules.changed(EntryType.INCOME to key)
        }
    }

    /** Only an explicit “以后同名沿用” overrides title recognition on new expenses. */
    internal fun exactExpenseTags(title: String): List<String> = synchronized(lock) {
        expenseRuleTags(exactExpenseRules[normalize(title)])
    }

    internal fun allRules() = synchronized(lock) { rules.all() }

    internal fun saveRule(
        original: AssistantRule?, type: EntryType, title: String, tags: List<String>, entries: List<LedgerEntry>
    ): Boolean = synchronized(lock) {
        val protectedIds = legacyManualIds(original, entries)
        if (!rules.save(original, type, title, tags)) return false
        persistManagedRules(protectedIds)
        true
    }

    internal fun removeRule(original: AssistantRule, entries: List<LedgerEntry>): Boolean = synchronized(lock) {
        val protectedIds = legacyManualIds(original, entries)
        if (!rules.remove(original)) return false
        persistManagedRules(protectedIds)
        true
    }

    // Very old manual marks can depend on the title fallback we are about to remove.
    private fun legacyManualIds(original: AssistantRule?, entries: List<LedgerEntry>): Set<String> {
        if (original?.type != EntryType.EXPENSE || original.title !in expenseRuleCache || manualCategoryIds.isEmpty())
            return emptySet()
        return entries.asSequence().filter {
            it.type == EntryType.EXPENSE && it.id.toString() in manualCategoryIds &&
                normalize(it.title) == original.title && isManualMultiCategory(it)
        }.map { it.id.toString() }.toSet()
    }

    private fun persistManagedRules(protectedIds: Set<String>) {
        val editor = preferences.edit()
        if (manualMultiCategoryIds.addAll(protectedIds)) editor.putStringSet(MANUAL_MULTI_CATEGORY_IDS, manualMultiCategoryIds.toSet())
        editor.putString(EXPENSE_RULES, JSONObject(expenseRuleCache as Map<*, *>).toString())
            .putString(MULTI_EXPENSE_RULES, JSONObject(multiExpenseRuleCache as Map<*, *>).toString())
            .putString(EXACT_EXPENSE_RULES, JSONObject(exactExpenseRules as Map<*, *>).toString())
            .putString(INCOME_RULES, JSONObject(incomeRuleCache as Map<*, *>).toString())
            .apply()
    }

    internal data class RuleUndo(
        val newManualTags: Set<String>,
        val newManualPlaces: Set<String>,
        val previous: Map<Pair<EntryType, String>, String?>,
        val applied: Map<Pair<EntryType, String>, String>,
        val revisions: Map<Pair<EntryType, String>, Long>
    )

    private fun ruleMap(type: EntryType) = if (type == EntryType.INCOME) incomeRuleCache else exactExpenseRules

    internal fun applyAssistantRules(changes: List<AssistantChange>, remember: Boolean): RuleUndo = synchronized(lock) {
        val tags = mutableSetOf<String>()
        val places = mutableSetOf<String>()
        val previous = mutableMapOf<Pair<EntryType, String>, String?>()
        val applied = mutableMapOf<Pair<EntryType, String>, String>()
        for ((before, after) in changes) {
            if (after == null) continue
            val id = after.id.toString()
            if ((before?.placeId != after.placeId || before?.placeName != after.placeName) && manualPlaceIds.add(id)) places += id
            if (before == null) continue
            if (before.multiLevelCategories != after.multiLevelCategories && manualMultiCategoryIds.add(id)) tags += id
            if (!remember || after.type == EntryType.NOTE) continue
            val value = if (after.type == EntryType.INCOME) after.incomeSource ?: continue
                else after.multiLevelCategories.joinToString(RULE_TAG_SEPARATOR)
            val key = after.type to normalize(after.title)
            val map = ruleMap(after.type)
            if (key !in previous) previous[key] = map[key.second]
            applied[key] = value
            map[key.second] = value
        }
        val undo = RuleUndo(tags, places, previous, applied, applied.keys.associateWith(rules::changed))
        saveAssistantRules(undo)
        undo
    }

    internal fun undoAssistantRules(undo: RuleUndo, restored: List<AssistantChange>) = synchronized(lock) {
        for ((changed, original) in restored) {
            if (changed == null) continue
            val id = changed.id.toString()
            if (id in undo.newManualTags) manualMultiCategoryIds.remove(id)
            if (id in undo.newManualPlaces) manualPlaceIds.remove(id)
            if (original == null) continue
            val key = changed.type to normalize(changed.title)
            val map = ruleMap(changed.type)
            if (!rules.unchanged(key, undo.revisions[key]) || map[key.second] != undo.applied[key]) continue
            val old = undo.previous[key]
            if (old == null) map.remove(key.second) else map[key.second] = old
            rules.changed(key)
        }
        saveAssistantRules(undo)
    }

    private fun saveAssistantRules(undo: RuleUndo) {
        val editor = preferences.edit()
        if (undo.newManualTags.isNotEmpty()) editor.putStringSet(MANUAL_MULTI_CATEGORY_IDS, manualMultiCategoryIds.toSet())
        if (undo.newManualPlaces.isNotEmpty()) editor.putStringSet(MANUAL_PLACE_IDS, manualPlaceIds.toSet())
        if (undo.applied.isNotEmpty()) {
            editor.putString(EXACT_EXPENSE_RULES, JSONObject(exactExpenseRules as Map<*, *>).toString())
            editor.putString(INCOME_RULES, JSONObject(incomeRuleCache as Map<*, *>).toString())
        }
        editor.apply()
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

    private fun readMap(key: String): Map<String, String> = runCatching {
        val json = JSONObject(preferences.getString(key, null).orEmpty())
        buildMap {
            json.keys().forEach { name ->
                json.optString(name).takeIf(String::isNotBlank)?.let { put(name, it) }
            }
        }
    }.getOrElse { emptyMap() }

    private fun normalize(title: String): String = normalizedRuleTitle(title)

    private companion object {
        const val EXPENSE_RULES = "expense_rules"
        const val EXACT_EXPENSE_RULES = "assistant_exact_expense_rules"
        const val MULTI_EXPENSE_RULES = "multi_expense_rules"
        const val INCOME_RULES = "income_rules"
        const val MANUAL_CATEGORY_IDS = "manual_category_ids"
        const val MANUAL_MULTI_CATEGORY_IDS = "manual_multi_category_ids"
        const val MANUAL_PLACE_IDS = "manual_place_ids"
        const val DISMISSED_TAG_RECOGNITION_PROPOSALS = "dismissed_tag_recognition_proposals"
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

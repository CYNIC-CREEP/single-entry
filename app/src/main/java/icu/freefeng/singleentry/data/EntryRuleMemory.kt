package icu.freefeng.singleentry.data

import android.content.Context
import org.json.JSONObject
import java.util.Locale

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
    private val incomeRuleCache = readMap(INCOME_RULES).toMutableMap()
    private val manualCategoryIds = preferences.getStringSet(MANUAL_CATEGORY_IDS, emptySet()).orEmpty().toMutableSet()
    private val manualPlaceIds = preferences.getStringSet(MANUAL_PLACE_IDS, emptySet()).orEmpty().toMutableSet()

    fun expenseCategory(title: String): String? = synchronized(lock) {
        expenseRuleCache[normalize(title)]?.takeIf(String::isNotBlank)
    }

    fun incomeSource(title: String): String? = synchronized(lock) {
        incomeRuleCache[normalize(title)]?.takeIf(String::isNotBlank)
    }

    fun rememberExpense(title: String, category: String) {
        if (title.isBlank() || category.isBlank()) return
        writeRule(EXPENSE_RULES, expenseRuleCache, title, category)
    }

    fun rememberIncome(title: String, source: String) {
        if (title.isBlank() || source.isBlank()) return
        writeRule(INCOME_RULES, incomeRuleCache, title, source)
    }

    fun expenseRules(): Map<String, String> = synchronized(lock) { expenseRuleCache.toMap() }

    fun markManualCategory(entryId: Long) {
        if (entryId > 0) addId(MANUAL_CATEGORY_IDS, entryId)
    }

    fun markManualCategories(entryIds: Collection<Long>) {
        synchronized(lock) {
            val changed = manualCategoryIds.addAll(entryIds.asSequence().filter { it > 0 }.map(Long::toString).toSet())
            if (changed) preferences.edit().putStringSet(MANUAL_CATEGORY_IDS, manualCategoryIds.toSet()).apply()
        }
    }

    fun isManualCategory(entryId: Long): Boolean = entryId > 0 && synchronized(lock) {
        entryId.toString() in manualCategoryIds
    }

    fun markManualPlace(entryId: Long) {
        if (entryId > 0) addId(MANUAL_PLACE_IDS, entryId)
    }

    fun isManualPlace(entryId: Long): Boolean = entryId > 0 && synchronized(lock) {
        entryId.toString() in manualPlaceIds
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

    private fun addId(key: String, entryId: Long) {
        synchronized(lock) {
            val ids = if (key == MANUAL_CATEGORY_IDS) manualCategoryIds else manualPlaceIds
            ids += entryId.toString()
            preferences.edit().putStringSet(key, ids.toSet()).apply()
        }
    }

    private fun normalize(title: String): String = title
        .trim()
        .lowercase(Locale.ROOT)
        .replace(Regex("\\s+"), " ")

    private companion object {
        const val EXPENSE_RULES = "expense_rules"
        const val INCOME_RULES = "income_rules"
        const val MANUAL_CATEGORY_IDS = "manual_category_ids"
        const val MANUAL_PLACE_IDS = "manual_place_ids"
    }
}

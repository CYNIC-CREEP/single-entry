package icu.freefeng.singleentry.data

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.time.YearMonth

data class AppPreferences(
    /** Average expense budget used by every month that has no explicit override. */
    val monthlyBudget: Double = 3000.0,
    /** Average income target used by every month that has no explicit override. */
    val monthlyIncomeTarget: Double = 0.0,
    /** Explicit monthly values keyed by ISO year-month, for example 2026-07. */
    val monthlyBudgetByMonth: Map<String, Double> = emptyMap(),
    /** Explicit monthly income targets keyed by ISO year-month. */
    val monthlyIncomeTargetByMonth: Map<String, Double> = emptyMap(),
    val financeSources: Set<String> = emptySet(),
    val themePalette: Int = 0,
    val nightMode: Boolean = false,
    /** When enabled, the app mirrors the phone's current light/dark appearance. */
    val followSystemNightMode: Boolean = false,
    /** Continuous 0..100 preference; 50 keeps the original standard size. */
    val layoutSize: Float = DEFAULT_SIZE_PERCENT,
    /** Continuous 0..100 preference; 50 keeps the original standard size. */
    val fontSize: Float = DEFAULT_SIZE_PERCENT,
    val fontStyle: Int = 0,
    /** 0 = horizontal slide with staggered reveal, 1 = gentle fade transition. */
    val analysisTransitionStyle: Int = 0,
    val hapticsEnabled: Boolean = true,
    val expandPlaceByDefault: Boolean = false,
    val showIncomeInSummary: Boolean = true,
    val showRecentFrequent: Boolean = true,
    /** Adds a rolling 30-day analysis period and opens analysis on it by default. */
    val recent30DaysAnalysisEnabled: Boolean = false,
    val autoClipboardRecognition: Boolean = true,
    val showSpecificTime: Boolean = false,
    val customEntryTimeEnabled: Boolean = false,
    /** Enables record cards in analysis detail screens to open their ledger day. */
    val jumpToDailyLedger: Boolean = false,
    val mergeSimilarExpenseKeywords: Boolean = false,
    /** Collapses multiple same-day secondary expense labels into their first-level category. */
    val mergeSimilarStatistics: Boolean = false,
    /** Entries explicitly removed from an automatically calculated merged group. */
    val mergeExcludedEntryIds: Set<Long> = emptySet(),
    val hideEntryMarkers: Boolean = false,
    /** User-defined marker order; an empty list means the built-in order. */
    val expenseCategoryOrder: List<String> = emptyList(),
    val incomeSourceOrder: List<String> = emptyList(),
    /** Hidden markers stay valid on existing entries but disappear from pickers. */
    val hiddenExpenseCategories: Set<String> = emptySet(),
    val hiddenIncomeSources: Set<String> = emptySet(),
    /** 0 = classic/normal markers, 1 = original cute marker drawings. */
    val markerStyle: Int = 1,
    /** Multi-level mode is deliberately independent from the single-level marker setup. */
    val multiLevelExpenseEnabled: Boolean = false,
    /** Allows selecting and recognizing more than one secondary expense label. */
    val multiTagSelectionEnabled: Boolean = false,
    val multiExpenseGroupOrder: List<String> = emptyList(),
    val hiddenMultiExpenseGroups: Set<String> = emptySet(),
    val multiExpenseItemOrder: Map<String, List<String>> = emptyMap(),
    val hiddenMultiExpenseItems: Set<String> = emptySet(),
    val autoCheckUpdates: Boolean = true,
    val dailyReminderEnabled: Boolean = false,
    val dailyReminderHour: Int = 21,
    val dailyReminderMinute: Int = 0,
    val profileName: String = "小橘账主",
    val profileAvatar: Int = 0,
    val profileImageUri: String = ""
)

class PreferencesStore(context: Context) {
    private val preferences = context.getSharedPreferences("single_entry_settings", Context.MODE_PRIVATE)

    fun load(): AppPreferences {
        val legacyTheme = preferences.getInt(KEY_LEGACY_THEME, 0)
        val sizeSchemaVersion = (preferences.all[KEY_SIZE_SCHEMA_VERSION] as? Number)?.toInt() ?: 1
        val layoutSize = decodeSizePercent(preferences.all[KEY_LAYOUT] as? Number, sizeSchemaVersion)
        val fontSize = decodeSizePercent(preferences.all[KEY_FONT_SIZE] as? Number, sizeSchemaVersion)
        if (sizeSchemaVersion < CONTINUOUS_SIZE_SCHEMA_VERSION) {
            preferences.edit {
                putFloat(KEY_LAYOUT, layoutSize)
                putFloat(KEY_FONT_SIZE, fontSize)
                putInt(KEY_SIZE_SCHEMA_VERSION, CONTINUOUS_SIZE_SCHEMA_VERSION)
            }
        }
        val generatedName = if (preferences.contains(KEY_PROFILE_NAME)) {
            preferences.getString(KEY_PROFILE_NAME, null).orEmpty().ifBlank { NEW_USER_NAMES.first() }
        } else NEW_USER_NAMES.random()
        val generatedAvatar = if (preferences.contains(KEY_PROFILE_AVATAR)) {
            preferences.getInt(KEY_PROFILE_AVATAR, 0)
        } else NEW_USER_AVATARS.random()
        if (!preferences.contains(KEY_PROFILE_NAME) || !preferences.contains(KEY_PROFILE_AVATAR)) {
            preferences.edit {
                if (!preferences.contains(KEY_PROFILE_NAME)) putString(KEY_PROFILE_NAME, generatedName)
                if (!preferences.contains(KEY_PROFILE_AVATAR)) putInt(KEY_PROFILE_AVATAR, generatedAvatar)
            }
        }
        val legacyBudget = preferences.getFloat(KEY_BUDGET, 3000f).toDouble()
        val legacyIncomeTarget = preferences.getFloat(KEY_INCOME_TARGET, 0f).toDouble()
        val savedMonthlyBudgets = decodeMonthlyValues(preferences.getString(KEY_MONTHLY_BUDGETS, null))
        val savedMonthlyIncomeTargets =
            decodeMonthlyValues(preferences.getString(KEY_MONTHLY_INCOME_TARGETS, null))
        return AppPreferences(
            monthlyBudget = legacyBudget,
            monthlyIncomeTarget = legacyIncomeTarget,
            monthlyBudgetByMonth = savedMonthlyBudgets,
            monthlyIncomeTargetByMonth = savedMonthlyIncomeTargets,
            financeSources = preferences.getStringSet(KEY_FINANCE_SOURCES, emptySet()).orEmpty().toSet(),
            themePalette = preferences.getInt(KEY_PALETTE, 0),
            nightMode = preferences.getBoolean(KEY_NIGHT, legacyTheme == 2),
            followSystemNightMode = preferences.getBoolean(KEY_FOLLOW_SYSTEM_NIGHT, false),
            layoutSize = layoutSize,
            fontSize = fontSize,
            fontStyle = preferences.getInt(KEY_FONT_STYLE, 0),
            analysisTransitionStyle = preferences.getInt(KEY_ANALYSIS_TRANSITION_STYLE, 0).coerceIn(0, 1),
            hapticsEnabled = preferences.getBoolean(KEY_HAPTICS, true),
            expandPlaceByDefault = preferences.getBoolean(KEY_EXPAND_PLACE, false),
            showIncomeInSummary = preferences.getBoolean(KEY_SHOW_INCOME, true),
            showRecentFrequent = preferences.getBoolean(KEY_SHOW_RECENT_FREQUENT, true),
            recent30DaysAnalysisEnabled = preferences.getBoolean(KEY_RECENT_30_DAYS_ANALYSIS, false),
            autoClipboardRecognition = preferences.getBoolean(KEY_CLIPBOARD_RECOGNITION, true),
            showSpecificTime = preferences.getBoolean(KEY_SHOW_SPECIFIC_TIME, false),
            customEntryTimeEnabled = preferences.getBoolean(KEY_CUSTOM_ENTRY_TIME, false),
            jumpToDailyLedger = preferences.getBoolean(KEY_JUMP_TO_DAILY_LEDGER, false),
            mergeSimilarExpenseKeywords = preferences.getBoolean(KEY_MERGE_SIMILAR_EXPENSE_KEYWORDS, false),
            mergeSimilarStatistics = preferences.getBoolean(KEY_MERGE_SIMILAR_STATISTICS, false),
            mergeExcludedEntryIds = preferences
                .getStringSet(KEY_MERGE_EXCLUDED_ENTRY_IDS, emptySet())
                .orEmpty()
                .mapNotNull(String::toLongOrNull)
                .toSet(),
            hideEntryMarkers = preferences.getBoolean(KEY_HIDE_ENTRY_MARKERS, false),
            expenseCategoryOrder = decodeStringList(preferences.getString(KEY_EXPENSE_CATEGORY_ORDER, null)),
            incomeSourceOrder = decodeStringList(preferences.getString(KEY_INCOME_SOURCE_ORDER, null)),
            hiddenExpenseCategories = preferences.getStringSet(KEY_HIDDEN_EXPENSE_CATEGORIES, emptySet()).orEmpty().toSet(),
            hiddenIncomeSources = preferences.getStringSet(KEY_HIDDEN_INCOME_SOURCES, emptySet()).orEmpty().toSet(),
            markerStyle = preferences.getInt(KEY_MARKER_STYLE, 1).coerceIn(0, 1),
            multiLevelExpenseEnabled = preferences.getBoolean(KEY_MULTI_LEVEL_EXPENSE_ENABLED, false),
            multiTagSelectionEnabled = preferences.getBoolean(KEY_MULTI_TAG_SELECTION_ENABLED, false),
            multiExpenseGroupOrder = decodeStringList(preferences.getString(KEY_MULTI_EXPENSE_GROUP_ORDER, null)),
            hiddenMultiExpenseGroups = preferences.getStringSet(KEY_HIDDEN_MULTI_EXPENSE_GROUPS, emptySet()).orEmpty().toSet(),
            multiExpenseItemOrder = decodeStringListMap(preferences.getString(KEY_MULTI_EXPENSE_ITEM_ORDER, null)),
            hiddenMultiExpenseItems = preferences.getStringSet(KEY_HIDDEN_MULTI_EXPENSE_ITEMS, emptySet())
                .orEmpty().map(::canonicalMultiExpenseCategory).toSet(),
            autoCheckUpdates = preferences.getBoolean(KEY_UPDATES, true),
            dailyReminderEnabled = preferences.getBoolean(KEY_DAILY_REMINDER_ENABLED, false),
            dailyReminderHour = preferences.getInt(KEY_DAILY_REMINDER_HOUR, 21).coerceIn(0, 23),
            dailyReminderMinute = preferences.getInt(KEY_DAILY_REMINDER_MINUTE, 0).coerceIn(0, 59),
            profileName = generatedName,
            profileAvatar = generatedAvatar,
            profileImageUri = preferences.getString(KEY_PROFILE_IMAGE, "").orEmpty()
        )
    }

    fun save(value: AppPreferences) {
        preferences.edit {
            putFloat(KEY_BUDGET, value.monthlyBudget.toFloat())
            putFloat(KEY_INCOME_TARGET, value.monthlyIncomeTarget.toFloat())
            putString(KEY_MONTHLY_BUDGETS, encodeMonthlyValues(value.monthlyBudgetByMonth))
            putString(KEY_MONTHLY_INCOME_TARGETS, encodeMonthlyValues(value.monthlyIncomeTargetByMonth))
            putStringSet(KEY_FINANCE_SOURCES, value.financeSources)
            putInt(KEY_PALETTE, value.themePalette)
            putBoolean(KEY_NIGHT, value.nightMode)
            putBoolean(KEY_FOLLOW_SYSTEM_NIGHT, value.followSystemNightMode)
            putFloat(KEY_LAYOUT, value.layoutSize.coerceIn(MIN_SIZE_PERCENT, MAX_SIZE_PERCENT))
            putFloat(KEY_FONT_SIZE, value.fontSize.coerceIn(MIN_SIZE_PERCENT, MAX_SIZE_PERCENT))
            putInt(KEY_SIZE_SCHEMA_VERSION, CONTINUOUS_SIZE_SCHEMA_VERSION)
            putInt(KEY_FONT_STYLE, value.fontStyle)
            putInt(KEY_ANALYSIS_TRANSITION_STYLE, value.analysisTransitionStyle.coerceIn(0, 1))
            putBoolean(KEY_HAPTICS, value.hapticsEnabled)
            putBoolean(KEY_EXPAND_PLACE, value.expandPlaceByDefault)
            putBoolean(KEY_SHOW_INCOME, value.showIncomeInSummary)
            putBoolean(KEY_SHOW_RECENT_FREQUENT, value.showRecentFrequent)
            putBoolean(KEY_RECENT_30_DAYS_ANALYSIS, value.recent30DaysAnalysisEnabled)
            putBoolean(KEY_CLIPBOARD_RECOGNITION, value.autoClipboardRecognition)
            putBoolean(KEY_SHOW_SPECIFIC_TIME, value.showSpecificTime)
            putBoolean(KEY_CUSTOM_ENTRY_TIME, value.customEntryTimeEnabled)
            putBoolean(KEY_JUMP_TO_DAILY_LEDGER, value.jumpToDailyLedger)
            putBoolean(KEY_MERGE_SIMILAR_EXPENSE_KEYWORDS, value.mergeSimilarExpenseKeywords)
            putBoolean(KEY_MERGE_SIMILAR_STATISTICS, value.mergeSimilarStatistics)
            putStringSet(KEY_MERGE_EXCLUDED_ENTRY_IDS, value.mergeExcludedEntryIds.map(Long::toString).toSet())
            putBoolean(KEY_HIDE_ENTRY_MARKERS, value.hideEntryMarkers)
            putString(KEY_EXPENSE_CATEGORY_ORDER, encodeStringList(value.expenseCategoryOrder))
            putString(KEY_INCOME_SOURCE_ORDER, encodeStringList(value.incomeSourceOrder))
            putStringSet(KEY_HIDDEN_EXPENSE_CATEGORIES, value.hiddenExpenseCategories)
            putStringSet(KEY_HIDDEN_INCOME_SOURCES, value.hiddenIncomeSources)
            putInt(KEY_MARKER_STYLE, value.markerStyle.coerceIn(0, 1))
            putBoolean(KEY_MULTI_LEVEL_EXPENSE_ENABLED, value.multiLevelExpenseEnabled)
            putBoolean(KEY_MULTI_TAG_SELECTION_ENABLED, value.multiTagSelectionEnabled)
            putString(KEY_MULTI_EXPENSE_GROUP_ORDER, encodeStringList(value.multiExpenseGroupOrder))
            putStringSet(KEY_HIDDEN_MULTI_EXPENSE_GROUPS, value.hiddenMultiExpenseGroups)
            putString(KEY_MULTI_EXPENSE_ITEM_ORDER, encodeStringListMap(value.multiExpenseItemOrder))
            putStringSet(KEY_HIDDEN_MULTI_EXPENSE_ITEMS, value.hiddenMultiExpenseItems)
            putBoolean(KEY_UPDATES, value.autoCheckUpdates)
            putBoolean(KEY_DAILY_REMINDER_ENABLED, value.dailyReminderEnabled)
            putInt(KEY_DAILY_REMINDER_HOUR, value.dailyReminderHour.coerceIn(0, 23))
            putInt(KEY_DAILY_REMINDER_MINUTE, value.dailyReminderMinute.coerceIn(0, 59))
            putString(KEY_PROFILE_NAME, value.profileName.trim())
            putInt(KEY_PROFILE_AVATAR, value.profileAvatar)
            putString(KEY_PROFILE_IMAGE, value.profileImageUri)
        }
    }

    fun lastClipboardFingerprint(): String = preferences.getString(KEY_CLIPBOARD_FINGERPRINT, "").orEmpty()

    fun rememberClipboardFingerprint(value: String) {
        preferences.edit { putString(KEY_CLIPBOARD_FINGERPRINT, value) }
    }

    internal fun acknowledgedReleaseVersion(): String? =
        preferences.getString(KEY_ACKNOWLEDGED_RELEASE, null)

    internal fun acknowledgeRelease(version: String) {
        preferences.edit { putString(KEY_ACKNOWLEDGED_RELEASE, version) }
    }

    fun needsEntryCategoryMigration(version: Int): Boolean =
        preferences.getInt(KEY_ENTRY_CATEGORY_MIGRATION, 0) < version

    fun markEntryCategoryMigration(version: Int) {
        preferences.edit { putInt(KEY_ENTRY_CATEGORY_MIGRATION, version) }
    }

    fun needsMultiExpenseAudit(version: Int): Boolean =
        preferences.getInt(KEY_MULTI_EXPENSE_AUDIT, 0) < version

    fun markMultiExpenseAudit(version: Int) {
        preferences.edit { putInt(KEY_MULTI_EXPENSE_AUDIT, version) }
    }

    companion object {
        private const val KEY_BUDGET = "monthly_budget"
        private const val KEY_INCOME_TARGET = "monthly_income_target"
        private const val KEY_MONTHLY_BUDGETS = "monthly_budgets_by_month"
        private const val KEY_MONTHLY_INCOME_TARGETS = "monthly_income_targets_by_month"
        private const val KEY_FINANCE_SOURCES = "finance_sources"
        private const val KEY_LEGACY_THEME = "theme_mode"
        private const val KEY_PALETTE = "theme_palette"
        private const val KEY_NIGHT = "night_mode"
        private const val KEY_FOLLOW_SYSTEM_NIGHT = "follow_system_night_mode"
        private const val KEY_LAYOUT = "layout_size"
        private const val KEY_FONT_SIZE = "font_size"
        private const val KEY_SIZE_SCHEMA_VERSION = "continuous_size_schema_version"
        private const val KEY_FONT_STYLE = "font_style"
        private const val KEY_ANALYSIS_TRANSITION_STYLE = "analysis_transition_style"
        private const val KEY_HAPTICS = "haptics"
        private const val KEY_EXPAND_PLACE = "expand_place"
        private const val KEY_SHOW_INCOME = "show_income"
        private const val KEY_SHOW_RECENT_FREQUENT = "show_recent_frequent"
        private const val KEY_RECENT_30_DAYS_ANALYSIS = "recent_30_days_analysis"
        private const val KEY_CLIPBOARD_RECOGNITION = "auto_clipboard_recognition"
        private const val KEY_SHOW_SPECIFIC_TIME = "show_specific_time"
        private const val KEY_CUSTOM_ENTRY_TIME = "custom_entry_time"
        private const val KEY_JUMP_TO_DAILY_LEDGER = "jump_to_daily_ledger"
        private const val KEY_MERGE_SIMILAR_EXPENSE_KEYWORDS = "merge_similar_expense_keywords"
        private const val KEY_MERGE_SIMILAR_STATISTICS = "merge_similar_statistics"
        private const val KEY_MERGE_EXCLUDED_ENTRY_IDS = "merge_excluded_entry_ids"
        private const val KEY_HIDE_ENTRY_MARKERS = "hide_entry_markers"
        private const val KEY_EXPENSE_CATEGORY_ORDER = "expense_category_order"
        private const val KEY_INCOME_SOURCE_ORDER = "income_source_order"
        private const val KEY_HIDDEN_EXPENSE_CATEGORIES = "hidden_expense_categories"
        private const val KEY_HIDDEN_INCOME_SOURCES = "hidden_income_sources"
        private const val KEY_MARKER_STYLE = "marker_style"
        private const val KEY_MULTI_LEVEL_EXPENSE_ENABLED = "multi_level_expense_enabled"
        private const val KEY_MULTI_TAG_SELECTION_ENABLED = "multi_tag_selection_enabled"
        private const val KEY_MULTI_EXPENSE_GROUP_ORDER = "multi_expense_group_order"
        private const val KEY_HIDDEN_MULTI_EXPENSE_GROUPS = "hidden_multi_expense_groups"
        private const val KEY_MULTI_EXPENSE_ITEM_ORDER = "multi_expense_item_order"
        private const val KEY_HIDDEN_MULTI_EXPENSE_ITEMS = "hidden_multi_expense_items"
        private const val KEY_ENTRY_CATEGORY_MIGRATION = "entry_category_migration"
        private const val KEY_MULTI_EXPENSE_AUDIT = "multi_expense_audit"
        private const val KEY_UPDATES = "auto_check_updates"
        private const val KEY_ACKNOWLEDGED_RELEASE = "acknowledged_release_version"
        private const val KEY_DAILY_REMINDER_ENABLED = "daily_reminder_enabled"
        private const val KEY_DAILY_REMINDER_HOUR = "daily_reminder_hour"
        private const val KEY_DAILY_REMINDER_MINUTE = "daily_reminder_minute"
        private const val KEY_PROFILE_NAME = "profile_name"
        private const val KEY_PROFILE_AVATAR = "profile_avatar"
        private const val KEY_PROFILE_IMAGE = "profile_image_uri"
        private const val KEY_CLIPBOARD_FINGERPRINT = "clipboard_suggestion_fingerprint"
        private val NEW_USER_NAMES = listOf("小橘账主", "糯米账房", "桃桃存钱罐", "云朵记账员", "小鲸管家", "晚风账本")
        private val NEW_USER_AVATARS = 0..5
    }
}

private fun decodeStringList(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
        val array = JSONArray(raw)
        buildList {
            for (index in 0 until array.length()) {
                array.optString(index).trim().takeIf { it.isNotEmpty() }?.let(::add)
            }
        }.distinct()
    }.getOrDefault(emptyList())
}

private fun encodeStringList(values: List<String>): String =
    JSONArray(values.map(String::trim).filter(String::isNotEmpty).distinct()).toString()

private fun decodeStringListMap(raw: String?): Map<String, List<String>> {
    if (raw.isNullOrBlank()) return emptyMap()
    return runCatching {
        val json = JSONObject(raw)
        buildMap {
            json.keys().forEach { key ->
                val array = json.optJSONArray(key) ?: return@forEach
                val values = buildList {
                    for (index in 0 until array.length()) {
                        array.optString(index).trim().takeIf { it.isNotEmpty() }?.let(::add)
                    }
                }.distinct()
                if (values.isNotEmpty()) put(key, values)
            }
        }
    }.getOrDefault(emptyMap())
}

private fun encodeStringListMap(values: Map<String, List<String>>): String =
    JSONObject().apply {
        values.forEach { (key, order) ->
            if (key.isNotBlank()) put(key, JSONArray(order.filter(String::isNotBlank).distinct()))
        }
    }.toString()

data class MonthlyBudgetValues(
    val expenseBudget: Double,
    val incomeTarget: Double
)

/**
 * Returns the values effective for [month].
 *
 * A month without an explicit override uses the average budget/target. Monthly
 * overrides are intentionally isolated: changing June must not silently alter
 * July or any later month.
 */
fun AppPreferences.budgetForMonth(month: YearMonth): MonthlyBudgetValues =
    MonthlyBudgetValues(
        expenseBudget = monthlyValue(
            month = month,
            values = monthlyBudgetByMonth,
            fallback = monthlyBudget
        ),
        incomeTarget = monthlyValue(
            month = month,
            values = monthlyIncomeTargetByMonth,
            fallback = monthlyIncomeTarget
        )
    )

fun AppPreferences.budgetForMonth(monthKey: String): MonthlyBudgetValues =
    budgetForMonth(runCatching { YearMonth.parse(monthKey) }.getOrElse { YearMonth.now() })

fun AppPreferences.expenseBudgetForYear(year: Int): Double =
    (1..12).sumOf { month -> budgetForMonth(YearMonth.of(year, month)).expenseBudget }

private fun monthlyValue(
    month: YearMonth,
    values: Map<String, Double>,
    fallback: Double
): Double {
    values[month.toString()]?.takeIf { it.isFinite() }?.let { return it.coerceAtLeast(0.0) }
    return fallback.takeIf { it.isFinite() }?.coerceAtLeast(0.0)
        ?: 0.0
}

private fun decodeMonthlyValues(raw: String?): Map<String, Double> {
    if (raw.isNullOrBlank()) return emptyMap()
    return runCatching {
        val json = JSONObject(raw)
        buildMap {
            json.keys().forEach { key ->
                val month = runCatching { YearMonth.parse(key) }.getOrNull()
                val value = json.optDouble(key, Double.NaN)
                if (month != null && value.isFinite()) put(month.toString(), value.coerceAtLeast(0.0))
            }
        }
    }.getOrDefault(emptyMap())
}

private fun encodeMonthlyValues(values: Map<String, Double>): String =
    JSONObject().apply {
        values.toSortedMap().forEach { (key, value) ->
            if (runCatching { YearMonth.parse(key) }.isSuccess && value.isFinite()) {
                put(key, value.coerceAtLeast(0.0))
            }
        }
    }.toString()

const val MIN_SIZE_PERCENT = 0f
const val DEFAULT_SIZE_PERCENT = 50f
const val MAX_SIZE_PERCENT = 100f
internal const val CONTINUOUS_SIZE_SCHEMA_VERSION = 2

/**
 * Converts the old 0/1/2 size setting to the continuous scale and clamps new values.
 * Kept independent of Android so migration behavior can be covered by local unit tests.
 */
internal fun decodeSizePercent(raw: Number?, schemaVersion: Int): Float {
    val value = raw?.toFloat() ?: return DEFAULT_SIZE_PERCENT
    if (!value.isFinite()) return DEFAULT_SIZE_PERCENT
    return if (schemaVersion < CONTINUOUS_SIZE_SCHEMA_VERSION && value in 0f..2f) {
        value * 50f
    } else {
        value.coerceIn(MIN_SIZE_PERCENT, MAX_SIZE_PERCENT)
    }
}

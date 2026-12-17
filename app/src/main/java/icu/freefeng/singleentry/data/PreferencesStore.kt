package icu.freefeng.singleentry.data

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.YearMonth

internal const val DEFAULT_CLIPBOARD_ENTRY_LIMIT = 5
internal const val DEFAULT_CLIPBOARD_SEPARATORS = "+"

internal fun decodeClipboardEntryLimit(value: Int): Int? = when {
    value == 0 -> null
    value > 0 -> value
    else -> DEFAULT_CLIPBOARD_ENTRY_LIMIT
}

private val clipboardSeparatorCategories = setOf(
    CharCategory.DASH_PUNCTUATION, CharCategory.START_PUNCTUATION, CharCategory.END_PUNCTUATION,
    CharCategory.CONNECTOR_PUNCTUATION, CharCategory.OTHER_PUNCTUATION, CharCategory.MATH_SYMBOL,
    CharCategory.MODIFIER_SYMBOL, CharCategory.OTHER_SYMBOL
)

internal fun isClipboardSeparator(value: Char): Boolean =
    value !in ".．-－/／:：" && value.category in clipboardSeparatorCategories

internal fun normalizeClipboardSeparators(value: String): String =
    value.filter(::isClipboardSeparator).toSet().joinToString("")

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
    val expandPlaceByDefault: Boolean = false,
    val showIncomeInSummary: Boolean = true,
    val showRecentFrequent: Boolean = true,
    /** Adds a rolling 30-day analysis period and opens analysis on it by default. */
    val recent30DaysAnalysisEnabled: Boolean = false,
    val autoClipboardRecognition: Boolean = true,
    /** Null means no limit on the number of recognized entries. */
    val clipboardEntryLimit: Int? = DEFAULT_CLIPBOARD_ENTRY_LIMIT,
    val clipboardLastFiniteLimit: Int = clipboardEntryLimit ?: DEFAULT_CLIPBOARD_ENTRY_LIMIT,
    val clipboardUseEntryDates: Boolean = true,
    /** Individual separators in addition to line breaks. */
    val clipboardSeparators: String = DEFAULT_CLIPBOARD_SEPARATORS,
    val showSpecificTime: Boolean = false,
    val customEntryTimeEnabled: Boolean = false,
    /** Collapses multiple same-day secondary expense labels into their first-level category. */
    val mergeSimilarStatistics: Boolean = false,
    /** Entries explicitly removed from an automatically calculated merged group. */
    val mergeExcludedEntryIds: Set<Long> = emptySet(),
    val hideEntryMarkers: Boolean = false,
    /** Allows selecting and recognizing more than one secondary expense label. */
    val multiTagSelectionEnabled: Boolean = true,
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

internal fun AppPreferences.withClipboardUnlimited(unlimited: Boolean): AppPreferences {
    val limit = clipboardEntryLimit ?: clipboardLastFiniteLimit
    return copy(clipboardEntryLimit = limit.takeUnless { unlimited }, clipboardLastFiniteLimit = limit)
}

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
        val savedMonthlyBudgets = decodeMonthlyValues(preferences.getString(KEY_MONTHLY_BUDGETS, null))
        val savedMonthlyIncomeTargets =
            decodeMonthlyValues(preferences.getString(KEY_MONTHLY_INCOME_TARGETS, null))
        return AppPreferences(
            monthlyBudget = decodeBudgetAmount(
                preferences.getLong(KEY_BUDGET_CENTS, -1L),
                preferences.getFloat(KEY_BUDGET, 3000f)
            ),
            monthlyIncomeTarget = decodeBudgetAmount(
                preferences.getLong(KEY_INCOME_TARGET_CENTS, -1L),
                preferences.getFloat(KEY_INCOME_TARGET, 0f)
            ),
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
            expandPlaceByDefault = preferences.getBoolean(KEY_EXPAND_PLACE, false),
            showIncomeInSummary = preferences.getBoolean(KEY_SHOW_INCOME, true),
            showRecentFrequent = preferences.getBoolean(KEY_SHOW_RECENT_FREQUENT, true),
            recent30DaysAnalysisEnabled = preferences.getBoolean(KEY_RECENT_30_DAYS_ANALYSIS, false),
            autoClipboardRecognition = preferences.getBoolean(KEY_CLIPBOARD_RECOGNITION, true),
            clipboardEntryLimit = decodeClipboardEntryLimit(
                preferences.getInt(KEY_CLIPBOARD_ENTRY_LIMIT, DEFAULT_CLIPBOARD_ENTRY_LIMIT)
            ),
            clipboardLastFiniteLimit = preferences.getInt(KEY_CLIPBOARD_LAST_LIMIT, DEFAULT_CLIPBOARD_ENTRY_LIMIT)
                .takeIf { it > 0 } ?: DEFAULT_CLIPBOARD_ENTRY_LIMIT,
            clipboardUseEntryDates = preferences.getBoolean(KEY_CLIPBOARD_USE_ENTRY_DATES, true),
            clipboardSeparators = normalizeClipboardSeparators(
                preferences.getString(KEY_CLIPBOARD_SEPARATORS, DEFAULT_CLIPBOARD_SEPARATORS) ?: DEFAULT_CLIPBOARD_SEPARATORS
            ),
            showSpecificTime = preferences.getBoolean(KEY_SHOW_SPECIFIC_TIME, false),
            customEntryTimeEnabled = preferences.getBoolean(KEY_CUSTOM_ENTRY_TIME, false),
            mergeSimilarStatistics = preferences.getBoolean(KEY_MERGE_SIMILAR_STATISTICS, false),
            mergeExcludedEntryIds = preferences
                .getStringSet(KEY_MERGE_EXCLUDED_ENTRY_IDS, emptySet())
                .orEmpty()
                .mapNotNull(String::toLongOrNull)
                .toSet(),
            hideEntryMarkers = preferences.getBoolean(KEY_HIDE_ENTRY_MARKERS, false),
            multiTagSelectionEnabled = preferences.getBoolean(KEY_MULTI_TAG_SELECTION_ENABLED, true),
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
            val budgetCents = value.monthlyBudget.toBudgetCents()
            val incomeCents = value.monthlyIncomeTarget.toBudgetCents()
            putLong(KEY_BUDGET_CENTS, budgetCents)
            putLong(KEY_INCOME_TARGET_CENTS, incomeCents)
            // Keep the old keys readable by installations using the float format.
            putFloat(KEY_BUDGET, (budgetCents / 100.0).toFloat())
            putFloat(KEY_INCOME_TARGET, (incomeCents / 100.0).toFloat())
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
            putBoolean(KEY_EXPAND_PLACE, value.expandPlaceByDefault)
            putBoolean(KEY_SHOW_INCOME, value.showIncomeInSummary)
            putBoolean(KEY_SHOW_RECENT_FREQUENT, value.showRecentFrequent)
            putBoolean(KEY_RECENT_30_DAYS_ANALYSIS, value.recent30DaysAnalysisEnabled)
            putBoolean(KEY_CLIPBOARD_RECOGNITION, value.autoClipboardRecognition)
            putInt(KEY_CLIPBOARD_ENTRY_LIMIT, value.clipboardEntryLimit ?: 0)
            putInt(KEY_CLIPBOARD_LAST_LIMIT, value.clipboardEntryLimit ?: value.clipboardLastFiniteLimit)
            putBoolean(KEY_CLIPBOARD_USE_ENTRY_DATES, value.clipboardUseEntryDates)
            putString(KEY_CLIPBOARD_SEPARATORS, normalizeClipboardSeparators(value.clipboardSeparators))
            putBoolean(KEY_SHOW_SPECIFIC_TIME, value.showSpecificTime)
            putBoolean(KEY_CUSTOM_ENTRY_TIME, value.customEntryTimeEnabled)
            putBoolean(KEY_MERGE_SIMILAR_STATISTICS, value.mergeSimilarStatistics)
            putStringSet(KEY_MERGE_EXCLUDED_ENTRY_IDS, value.mergeExcludedEntryIds.map(Long::toString).toSet())
            putBoolean(KEY_HIDE_ENTRY_MARKERS, value.hideEntryMarkers)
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

    companion object {
        private const val KEY_BUDGET = "monthly_budget"
        private const val KEY_INCOME_TARGET = "monthly_income_target"
        private const val KEY_BUDGET_CENTS = "monthly_budget_cents"
        private const val KEY_INCOME_TARGET_CENTS = "monthly_income_target_cents"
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
        private const val KEY_EXPAND_PLACE = "expand_place"
        private const val KEY_SHOW_INCOME = "show_income"
        private const val KEY_SHOW_RECENT_FREQUENT = "show_recent_frequent"
        private const val KEY_RECENT_30_DAYS_ANALYSIS = "recent_30_days_analysis"
        private const val KEY_CLIPBOARD_RECOGNITION = "auto_clipboard_recognition"
        private const val KEY_CLIPBOARD_ENTRY_LIMIT = "clipboard_entry_limit"
        private const val KEY_CLIPBOARD_LAST_LIMIT = "clipboard_last_finite_limit"
        private const val KEY_CLIPBOARD_USE_ENTRY_DATES = "clipboard_use_entry_dates"
        private const val KEY_CLIPBOARD_SEPARATORS = "clipboard_separators"
        private const val KEY_SHOW_SPECIFIC_TIME = "show_specific_time"
        private const val KEY_CUSTOM_ENTRY_TIME = "custom_entry_time"
        private const val KEY_MERGE_SIMILAR_STATISTICS = "merge_similar_statistics"
        private const val KEY_MERGE_EXCLUDED_ENTRY_IDS = "merge_excluded_entry_ids"
        private const val KEY_HIDE_ENTRY_MARKERS = "hide_entry_markers"
        private const val KEY_MULTI_TAG_SELECTION_ENABLED = "multi_tag_selection_enabled"
        private const val KEY_MULTI_EXPENSE_GROUP_ORDER = "multi_expense_group_order"
        private const val KEY_HIDDEN_MULTI_EXPENSE_GROUPS = "hidden_multi_expense_groups"
        private const val KEY_MULTI_EXPENSE_ITEM_ORDER = "multi_expense_item_order"
        private const val KEY_HIDDEN_MULTI_EXPENSE_ITEMS = "hidden_multi_expense_items"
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

/** Use the decimal value the user entered. Truncating a binary product loses a cent for values such as 0.29. */
internal fun Double.toBudgetCents(): Long {
    if (!isFinite() || this <= 0.0) return 0L
    return BigDecimal.valueOf(this).movePointRight(2).setScale(0, RoundingMode.HALF_UP)
        .min(BigDecimal.valueOf(Long.MAX_VALUE)).toLong()
}

internal fun decodeBudgetAmount(cents: Long, legacy: Float): Double =
    (if (cents >= 0L) cents else legacy.toDouble().toBudgetCents()) / 100.0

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
    (1..12).sumOf { month ->
        budgetForMonth(YearMonth.of(year, month)).expenseBudget.toBudgetCents().toDouble()
    } / 100.0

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

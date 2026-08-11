package icu.freefeng.singleentry.ui.screens

import icu.freefeng.singleentry.data.EntryClassifier
import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.PlaceKind
import icu.freefeng.singleentry.data.classifyMultiExpense
import icu.freefeng.singleentry.data.multiExpenseGroupIdOfCategory
import icu.freefeng.singleentry.data.multiExpenseItemOf
import java.util.Locale

internal enum class EntryContextMode {
    NONE,
    FREQUENT_PLACE,
    RAIL_ROUTE
}

/**
 * Chooses the optional context controls shown under an expense.
 *
 * Route fields deliberately take priority over the broad food/place heuristics,
 * and non-place purchases never expose the frequent-place actions.
 */
internal fun entryContextMode(
    type: EntryType,
    title: String,
    storedCategory: String? = null,
    recognizedPlaceKind: PlaceKind? = null
): EntryContextMode {
    if (type != EntryType.EXPENSE || title.isBlank()) return EntryContextMode.NONE
    if (isRailJourney(title, storedCategory)) return EntryContextMode.RAIL_ROUTE

    if (recognizedPlaceKind in frequentPlaceKinds) return EntryContextMode.FREQUENT_PLACE

    val singleCategory = EntryClassifier.classifyExpense(title)
    val multiCategory = classifyMultiExpense(title)
    val categories = listOfNotNull(storedCategory, singleCategory, multiCategory)
    return if (categories.any(::isFrequentPlaceCategory)) {
        EntryContextMode.FREQUENT_PLACE
    } else {
        EntryContextMode.NONE
    }
}

private val frequentPlaceKinds = setOf(
    PlaceKind.RESTAURANT,
    PlaceKind.TEA_DRINK,
    PlaceKind.SUPERMARKET,
    PlaceKind.BAKERY
)

private val frequentPlaceSingleCategories = setOf(
    "meal",
    "drink",
    "shopping",
    "bread",
    "cake"
)

private val frequentPlaceMultiGroups = setOf("meals", "drinks", "groceries")

private fun isFrequentPlaceCategory(category: String): Boolean {
    if (category in frequentPlaceSingleCategories) return true
    val group = multiExpenseGroupIdOfCategory(category)
        ?: multiExpenseItemOf(category)?.groupId
    return group in frequentPlaceMultiGroups
}

private fun isRailJourney(title: String, storedCategory: String?): Boolean {
    val normalizedTitle = title.lowercase(Locale.ROOT).replace(Regex("[\\s·•_()（）【】\\[\\]{}'\"-]+"), "")
    // “电动车” contains the literal substring “动车”, but it is not a rail
    // journey.  Only an unprefixed 动车 (or the other explicit rail words)
    // should expose the departure/destination controls.
    val railTitle = railJourneyHints.any(normalizedTitle::contains) ||
        Regex("(?<!电)动车").containsMatchIn(normalizedTitle)
    val categoryLabel = storedCategory?.let { multiExpenseItemOf(it)?.label }.orEmpty()
    val railCategory = categoryLabel in setOf("火车", "高铁", "火车票", "高铁票")
    return railTitle || railCategory
}

private val railJourneyHints = listOf(
    "高铁",
    "火车",
    "列车",
    "铁路"
)

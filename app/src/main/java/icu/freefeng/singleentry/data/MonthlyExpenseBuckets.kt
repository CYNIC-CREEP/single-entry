package icu.freefeng.singleentry.data

private val diningMultiGroups = setOf("meals", "drinks")
private val shoppingMultiGroups = setOf(
    "groceries", "fresh", "home_daily", "appliances", "fashion", "digital", "pets", "study"
)
private val excludedDigitalShoppingLeaves = setOf("话费", "流量", "宽带", "车充")

/** All first-level multi-tag groups represented by the saved primary/secondary labels. */
fun LedgerEntry.multiExpenseGroupIds(): Set<String> = buildSet {
    sequenceOf(category, multiLevelCategory)
        .filterNotNull()
        .plus(multiLevelCategories.asSequence())
        .forEach { value ->
            multiExpenseGroupIdOfCategory(value)?.let(::add)
            if (value.startsWith("multi:")) value.split(':').getOrNull(1)?.let(::add)
        }
}

fun LedgerEntry.isMultiLevelDiningExpense(): Boolean =
    multiExpenseGroupIds().any(diningMultiGroups::contains)

fun LedgerEntry.isMultiLevelShoppingExpense(): Boolean {
    val groups = multiExpenseGroupIds()
    if (groups.none(shoppingMultiGroups::contains)) return false
    if (groups.any { it != "digital" && it in shoppingMultiGroups }) return true

    val digitalLeaves = sequenceOf(category, multiLevelCategory)
        .filterNotNull()
        .plus(multiLevelCategories.asSequence())
        .filter { it.startsWith("multi:digital:") }
        .map { it.substringAfterLast(':') }
        .toList()
    // A broad first-level 数码通讯 choice counts as shopping. Concrete
    // recurring communication and 车充 labels are deliberately excluded.
    return digitalLeaves.isEmpty() || digitalLeaves.any { it !in excludedDigitalShoppingLeaves }
}

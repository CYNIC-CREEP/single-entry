package icu.freefeng.singleentry.data

// A query vocabulary only. This does not classify or change the user's ledger.
private val burgerChains = setOf(
    "肯德基", "麦当劳", "华莱士", "塔斯汀中国汉堡", "牛约堡", "汉堡王", "德克士",
    "派乐汉堡", "贝克汉堡", "卡乐星", "Shake Shack", "Five Guys", "乐堡士", "麦肯基"
)
private val otherFastFoodChains = setOf(
    "必胜客", "达美乐披萨", "尊宝比萨", "棒约翰", "赛百味", "正新鸡排", "叫了个炸鸡",
    "大米先生", "真功夫", "老娘舅", "南城香", "永和大王", "吉野家", "食其家"
)
// These restaurants remain searchable by name, even when excluded from the two grouped queries.
private val individualChains = setOf("老乡鸡", "乡村基")
private val chainAliases = buildMap {
    for (brand in burgerChains + otherFastFoodChains + individualChains) {
        for (alias in canonicalPlaceAliases(brand, PlaceKind.RESTAURANT) + brand) {
            put(normalizePlaceNameForComparison(alias), brand)
        }
    }
    put("金拱门", "麦当劳")
    put("麦乐送", "麦当劳")
    put("麦当当", "麦当劳")
    put("尊宝披萨", "尊宝比萨")
    for (alias in listOf("老鄉雞", "老乡基", "肥西老母鸡", "laoxiangji", "lxj")) put(alias, "老乡鸡")
    for (alias in listOf("鄉村基", "乡村鸡", "xiangcunji", "xcj", "countrystylecooking")) put(alias, "乡村基")
}

/** An explicit chain query must never become an all-fast-food query. */
internal fun assistantFastFoodBrand(text: String): String? =
    if (text in burgerChains || text in otherFastFoodChains) text else chainAliases[normalizePlaceNameForComparison(text)]

private fun chainPatternFor(names: Set<String>) = Regex(names.sortedByDescending { it.length }.joinToString("|") {
    val literal = Regex.escape(it)
    if (it.first() in 'a'..'z') "(?<![a-z])$literal(?![a-z])" else literal
})
private val chainPattern = chainPatternFor(chainAliases.keys)
private val excludedPattern = chainPatternFor(chainAliases.filterValues { it in individualChains }.keys)
private val burgerWords = Regex("汉堡|鸡腿堡|牛肉堡|鸡肉堡|香辣鸡堡|巨无霸|麦香鸡|(?<![a-z])(?:ham)?burgers?(?![a-z])")
private val quickMealWords = Regex("快餐(?!盒|具)|炸鸡|鸡肉卷|薯条|披萨|比萨|(?<![a-z])(?:pizza|fastfood)(?![a-z])")
private val fastFoodTags = setOf("快餐", "炸鸡", "披萨", "鸡肉卷", "薯条")

private fun String.matchesFoodName(matches: (String) -> Boolean): Boolean {
    val compact = normalizePlaceNameForComparison(this)
    if (matches(compact)) return true
    // Compaction handles "Pizza Hut", but "KFC lunch" also needs its original word boundary.
    return compact.any { it in 'a'..'z' } && matches(normalizeAssistantText(this))
}

private fun LedgerEntry.hasFoodName(merchants: AssistantMerchantIndex?, matches: (String) -> Boolean): Boolean {
    val place = (merchants?.recordedName(this) ?: placeName)?.takeIf { it.isNotBlank() }
    if (place != null && place.matchesFoodName(matches)) return true
    if (title.matchesFoodName(matches)) return true
    // A nickname in a title may refer to a saved restaurant only when the row has no explicit place.
    return merchants?.restaurantNamesFor(place ?: title).orEmpty().any { it.matchesFoodName(matches) }
}

internal fun isAssistantFastFoodExcludedBrand(name: String): Boolean =
    name.matchesFoodName(excludedPattern::containsMatchIn)

internal fun isAssistantFastFoodExcluded(entry: LedgerEntry, merchants: AssistantMerchantIndex? = null): Boolean =
    entry.hasFoodName(merchants, excludedPattern::containsMatchIn)

internal fun matchesAssistantFastFoodBrand(
    entry: LedgerEntry, brand: String, merchants: AssistantMerchantIndex
): Boolean {
    if (entry.type != EntryType.EXPENSE) return false
    val target = assistantFastFoodBrand(brand) ?: return false
    return entry.hasFoodName(merchants) { value ->
        chainPattern.findAll(value).any { chainAliases[it.value] == target }
    }
}

internal fun isAssistantFastFood(
    entry: LedgerEntry, burgersOnly: Boolean = false, merchants: AssistantMerchantIndex? = null
): Boolean {
    // A restaurant exclusion wins over both a menu keyword and any explicitly stored meal tag.
    if (entry.type != EntryType.EXPENSE || isAssistantFastFoodExcluded(entry, merchants)) return false
    val tags = entry.withMultiExpenseTags().multiLevelCategories
    fun relevant(label: String) = label == "汉堡" || (!burgersOnly && label in fastFoodTags)
    if (relevant(entry.category) || tags.any { it.startsWith("multi:meals:") && relevant(it.substringAfterLast(':')) }) {
        return true
    }
    val named = entry.hasFoodName(merchants) { value ->
        burgerWords.containsMatchIn(value) || (!burgersOnly && quickMealWords.containsMatchIn(value)) ||
            chainPattern.findAll(value).any { !burgersOnly || chainAliases[it.value] in burgerChains }
    }
    // Do not infer a meal from e.g. a taxi to a restaurant or a subscription mentioning its name.
    return named && (tags.all { it == "multi-group:misc" || it == "multi:misc:其他杂项" } || isAssistantDining(entry, tags))
}

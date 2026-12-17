package icu.freefeng.singleentry.data

import java.text.Normalizer
import java.util.Locale

/**
 * Keeps different spellings of the same chain from becoming duplicate places.
 *
 * The preferred name is only used for exact brand aliases. Branch names such as
 * "麦当劳万达店" deliberately keep their original identity.
 */
private data class PlaceAliasGroup(
    val kind: PlaceKind,
    val preferredName: String,
    val aliases: Set<String>
)

private val placeAliasGroups = listOf(
    PlaceAliasGroup(PlaceKind.RESTAURANT, "肯德基", setOf("肯德基", "KFC")),
    PlaceAliasGroup(PlaceKind.RESTAURANT, "麦当劳", setOf("麦当劳", "McDonald's", "McDonalds", "McDonald")),
    PlaceAliasGroup(PlaceKind.RESTAURANT, "必胜客", setOf("必胜客", "必胜客宅急送", "Pizza Hut", "PizzaHut")),
    PlaceAliasGroup(PlaceKind.RESTAURANT, "汉堡王", setOf("汉堡王", "Burger King")),
    PlaceAliasGroup(PlaceKind.RESTAURANT, "德克士", setOf("德克士", "Dicos")),
    PlaceAliasGroup(PlaceKind.RESTAURANT, "塔斯汀中国汉堡", setOf("塔斯汀", "塔斯汀中国汉堡", "Tastien")),
    PlaceAliasGroup(PlaceKind.RESTAURANT, "华莱士", setOf("华莱士", "华莱士全鸡汉堡", "Wallace")),
    PlaceAliasGroup(PlaceKind.RESTAURANT, "达美乐披萨", setOf("达美乐", "达美乐披萨", "Domino's", "Dominos")),
    PlaceAliasGroup(PlaceKind.RESTAURANT, "赛百味", setOf("赛百味", "Subway")),
    PlaceAliasGroup(PlaceKind.TEA_DRINK, "星巴克", setOf("星巴克", "Starbucks")),
    PlaceAliasGroup(PlaceKind.TEA_DRINK, "瑞幸咖啡", setOf("瑞幸", "瑞幸咖啡", "Luckin", "Luckin Coffee")),
    PlaceAliasGroup(PlaceKind.TEA_DRINK, "库迪咖啡", setOf("库迪", "库迪咖啡", "Cotti", "Cotti Coffee")),
    PlaceAliasGroup(PlaceKind.TEA_DRINK, "霸王茶姬", setOf("霸王茶姬", "霸王茶姬原叶鲜奶茶", "Chagee")),
    PlaceAliasGroup(PlaceKind.TEA_DRINK, "喜茶", setOf("喜茶", "喜茶GO", "Heytea")),
    PlaceAliasGroup(PlaceKind.TEA_DRINK, "奈雪的茶", setOf("奈雪", "奈雪的茶", "奈雪的茶PRO", "Nayuki")),
    PlaceAliasGroup(PlaceKind.TEA_DRINK, "蜜雪冰城", setOf("蜜雪冰城", "蜜雪冰城鲜果茶", "Mixue")),
    PlaceAliasGroup(PlaceKind.TEA_DRINK, "CoCo都可", setOf("CoCo", "CoCo都可", "都可茶饮")),
    PlaceAliasGroup(PlaceKind.TEA_DRINK, "一点点", setOf("一点点", "1点点")),
    PlaceAliasGroup(PlaceKind.SUPERMARKET, "大润发", setOf("大润发", "大润发超市", "RT-Mart", "RTMart")),
    PlaceAliasGroup(PlaceKind.SUPERMARKET, "沃尔玛", setOf("沃尔玛", "Walmart")),
    PlaceAliasGroup(PlaceKind.SUPERMARKET, "永辉超市", setOf("永辉", "永辉超市")),
    PlaceAliasGroup(PlaceKind.SUPERMARKET, "盒马鲜生", setOf("盒马", "盒马鲜生")),
    PlaceAliasGroup(PlaceKind.SUPERMARKET, "山姆会员商店", setOf("山姆", "山姆会员商店", "Sam's Club", "Sams Club")),
    PlaceAliasGroup(PlaceKind.SUPERMARKET, "开市客Costco", setOf("开市客", "开市客Costco", "Costco")),
    PlaceAliasGroup(PlaceKind.SUPERMARKET, "家乐福", setOf("家乐福", "Carrefour")),
    PlaceAliasGroup(PlaceKind.SUPERMARKET, "奥乐齐超市", setOf("奥乐齐超市", "奥乐齐", "ALDI", "ALDI超市", "奥乐齐ALDI", "ALDI奥乐齐")),
    PlaceAliasGroup(PlaceKind.BAKERY, "巴黎贝甜", setOf("巴黎贝甜", "Paris Baguette")),
    PlaceAliasGroup(PlaceKind.BAKERY, "泸溪河", setOf("泸溪河", "泸溪河桃酥")),
    PlaceAliasGroup(PlaceKind.BAKERY, "詹记桃酥", setOf("詹记", "詹记桃酥")),
    PlaceAliasGroup(PlaceKind.BAKERY, "超港", setOf("超港", "超港食品", "超港烘焙")),
    PlaceAliasGroup(PlaceKind.BAKERY, "面包新语", setOf("面包新语", "BreadTalk"))
)

private fun compactPlaceName(value: String): String = Normalizer
    .normalize(value.trim(), Normalizer.Form.NFKC)
    .lowercase(Locale.ROOT)
    .replace(Regex("[\\s·•'’`_.\\-—–（）()【】\\[\\]/\\\\]+"), "")

private val aliasGroupByKey: Map<String, PlaceAliasGroup> = buildMap {
    placeAliasGroups.forEach { group ->
        group.aliases.forEach { alias ->
            put("${group.kind.value}:${compactPlaceName(alias)}", group)
        }
    }
}

fun canonicalPlaceName(name: String, kind: PlaceKind): String {
    val clean = name.trim()
    if (clean.isBlank()) return clean
    return aliasGroupByKey["${kind.value}:${compactPlaceName(clean)}"]?.preferredName ?: clean
}

fun canonicalPlaceKey(name: String, kind: PlaceKind): String =
    "${kind.value}:${compactPlaceName(canonicalPlaceName(name, kind))}"

/**
 * Normalized form used by user-facing duplicate checks.
 *
 * NFKC folds full-width letters and brackets, while the Unicode character
 * classes remove whitespace and punctuation without changing meaningful
 * letters or numbers.
 */
fun normalizePlaceNameForComparison(name: String): String = Normalizer
    .normalize(name.trim(), Normalizer.Form.NFKC)
    .lowercase(Locale.ROOT)
    .replace(Regex("[\\s\\p{P}\\p{Z}_]+"), "")

enum class PlaceNameConflictType {
    EXACT,
    SIMILAR
}

data class PlaceNameConflict(
    val place: Place,
    val type: PlaceNameConflictType
)

/**
 * Finds an existing place that is either the same normalized identity or a
 * conservatively similar name. Similar matches are limited to the same kind
 * and a one-character edit, so distinct branches are not accidentally blocked.
 */
fun findPlaceNameConflict(
    name: String,
    kind: PlaceKind,
    existing: List<Place>,
    excludedId: Long = 0L
): PlaceNameConflict? {
    val normalized = normalizePlaceNameForComparison(name)
    if (normalized.isBlank()) return null
    val canonical = canonicalPlaceKey(name, kind)

    existing.asSequence()
        .filter { it.id != excludedId }
        .firstOrNull { place ->
            normalizePlaceNameForComparison(place.name) == normalized ||
                (place.kind == kind && canonicalPlaceKey(place.name, place.kind) == canonical)
        }
        ?.let { return PlaceNameConflict(it, PlaceNameConflictType.EXACT) }

    val candidateCore = placeComparisonCore(normalized)
    if (candidateCore.length < 4) return null
    existing.asSequence()
        .filter { it.id != excludedId && it.kind == kind }
        .firstOrNull { place ->
            val existingCore = placeComparisonCore(normalizePlaceNameForComparison(place.name))
            existingCore.length >= 4 &&
                candidateCore.take(2) == existingCore.take(2) &&
                levenshteinDistance(candidateCore, existingCore) <= 1
        }
        ?.let { return PlaceNameConflict(it, PlaceNameConflictType.SIMILAR) }

    return null
}

private val genericPlaceSuffixes = listOf(
    "\u65d7\u8230\u5e97",
    "\u8336\u996e\u5e97",
    "\u5496\u5561\u5e97",
    "\u9910\u5385",
    "\u8d85\u5e02",
    "\u95e8\u5e97",
    "\u5e97"
)

private fun placeComparisonCore(value: String): String =
    genericPlaceSuffixes.firstOrNull { value.endsWith(it) }
        ?.let { value.dropLast(it.length) }
        ?: value

private fun levenshteinDistance(left: String, right: String): Int {
    if (left == right) return 0
    if (left.isEmpty()) return right.length
    if (right.isEmpty()) return left.length
    var previous = IntArray(right.length + 1) { it }
    left.forEachIndexed { leftIndex, leftChar ->
        val current = IntArray(right.length + 1)
        current[0] = leftIndex + 1
        right.forEachIndexed { rightIndex, rightChar ->
            current[rightIndex + 1] = minOf(
                current[rightIndex] + 1,
                previous[rightIndex + 1] + 1,
                previous[rightIndex] + if (leftChar == rightChar) 0 else 1
            )
        }
        previous = current
    }
    return previous[right.length]
}

internal fun canonicalPlaceAliases(name: String, kind: PlaceKind): Set<String> =
    aliasGroupByKey[canonicalPlaceKey(name, kind)]?.aliases.orEmpty()

fun placeAliasSearchTerms(name: String, kind: PlaceKind): String = canonicalPlaceAliases(name, kind).joinToString(" ")

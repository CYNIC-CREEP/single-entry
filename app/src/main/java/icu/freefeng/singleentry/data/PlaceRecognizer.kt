package icu.freefeng.singleentry.data

import java.util.Locale

data class RecognizedPlace(val id: Long?, val name: String, val kind: PlaceKind? = null)

/** Keep the exact preview source separate from the two place fields we can change. */
internal data class PlaceRecognitionProposal(val source: LedgerEntry, val place: RecognizedPlace) {
    fun canApplyTo(
        saved: LedgerEntry?,
        placeNames: Map<Long, String>,
        isManual: (Long) -> Boolean,
    ): Boolean = source.id > 0 && source.type == EntryType.EXPENSE && saved == source &&
        source.placeId == null && source.placeName.isNullOrBlank() && !isManual(source.id) &&
        place.name.isNotBlank() && (place.id == null || placeNames[place.id] == place.name)
}

/** Infers a place from a short expense title without overriding a manual choice. */
object PlaceRecognizer {
    private val aliases = linkedMapOf(
        "肯德基" to listOf("肯德基", "kfc"),
        "麦当劳" to listOf("麦当劳", "mcdonalds", "mcdonald"),
        "必胜客" to listOf("必胜客", "pizzahut", "pizza hut"),
        "老乡鸡" to listOf("老乡鸡"),
        "汉堡王" to listOf("汉堡王", "burgerking", "burger king"),
        "德克士" to listOf("德克士", "dicos"),
        "华莱士" to listOf("华莱士"),
        "塔斯汀中国汉堡" to listOf("塔斯汀", "tastien"),
        "海底捞" to listOf("海底捞"),
        "星巴克" to listOf("星巴克", "starbucks"),
        "瑞幸咖啡" to listOf("瑞幸", "luckin"),
        "库迪咖啡" to listOf("库迪", "cotti"),
        "蜜雪冰城" to listOf("蜜雪冰城", "蜜雪"),
        "霸王茶姬" to listOf("霸王茶姬", "chagee"),
        "喜茶" to listOf("喜茶", "heytea"),
        "奈雪的茶" to listOf("奈雪的茶", "奈雪", "nayuki"),
        "大润发" to listOf("大润发", "rtmart", "rt-mart"),
        "沃尔玛" to listOf("沃尔玛", "walmart"),
        "永辉超市" to listOf("永辉超市", "永辉"),
        "奥乐齐超市" to canonicalPlaceAliases("奥乐齐超市", PlaceKind.SUPERMARKET).toList(),
        "盒马鲜生" to listOf("盒马鲜生", "盒马")
    )

    fun recognize(title: String, savedPlaces: List<Place>): RecognizedPlace? {
        val normalizedTitle = normalize(title)
        if (normalizedTitle.isBlank()) return null

        // A user's own place name has priority. Longest match avoids picking a
        // generic branch when a more precise saved branch is present.
        savedPlaces.asSequence()
            .flatMap { place ->
                sequenceOf(place.name).plus(place.aliases.asSequence())
                    .map { alias -> place to normalize(alias) }
            }
            .filter { (_, key) -> key.length >= 2 && normalizedTitle.contains(key) }
            .maxByOrNull { (_, key) -> key.length }
            ?.first
            ?.let { return RecognizedPlace(it.id.takeIf { id -> id > 0 }, it.name, it.kind) }

        aliases.forEach { (canonical, words) ->
            if (words.any { normalizedTitle.contains(normalize(it)) }) {
                val saved = savedPlaces.firstOrNull { place ->
                    val savedName = normalize(place.name)
                    savedName.contains(normalize(canonical)) || words.any { savedName.contains(normalize(it)) }
                }
                val catalogKind = PlaceCatalog.entries.firstOrNull { catalog ->
                    normalize(catalog.name).contains(normalize(canonical)) ||
                        words.any { normalize(catalog.name).contains(normalize(it)) }
                }?.kind
                return saved?.let { RecognizedPlace(it.id.takeIf { id -> id > 0 }, it.name, it.kind) }
                    ?: RecognizedPlace(null, canonical, catalogKind)
            }
        }

        // The built-in catalogue covers hundreds of additional local and
        // national restaurants. Prefer the longest name to avoid partial hits.
        val catalog = PlaceCatalog.entries.asSequence()
            .map { it to normalize(it.name) }
            .filter { (_, key) -> key.length >= 3 && normalizedTitle.contains(key) }
            .maxByOrNull { (_, key) -> key.length }
            ?.first ?: return null
        val saved = savedPlaces.firstOrNull {
            it.kind == catalog.kind && normalize(it.name).contains(normalize(catalog.name))
        }
        return saved?.let { RecognizedPlace(it.id.takeIf { id -> id > 0 }, it.name, it.kind) }
            ?: RecognizedPlace(null, catalog.name, catalog.kind)
    }

    private fun normalize(value: String): String = value
        .lowercase(Locale.ROOT)
        .replace(Regex("[\\s·•._()（）【】\\[\\]{}'\"-]+"), "")
}

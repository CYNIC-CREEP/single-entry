package icu.freefeng.singleentry.data

import java.text.Normalizer
import java.util.Locale

/**
 * Infers the most useful frequent-place bucket from an expense title.
 *
 * The catalogue is checked first so known chains keep their curated type. The
 * small keyword fallback is intentionally conservative: an unknown title is
 * stored as [PlaceKind.OTHER] instead of being forced into a restaurant.
 */
fun inferPlaceKind(name: String): PlaceKind {
    val key = compactPlaceHint(name)
    if (key.isBlank()) return PlaceKind.OTHER
    if (canonicalPlaceAliases(name, PlaceKind.SUPERMARKET).isNotEmpty()) return PlaceKind.SUPERMARKET

    PlaceCatalog.entries.asSequence()
        .map { it to compactPlaceHint(it.name) }
        .filter { (_, catalogKey) ->
            catalogKey.length >= 2 && (key.contains(catalogKey) || catalogKey.contains(key))
        }
        .maxByOrNull { (_, catalogKey) -> catalogKey.length }
        ?.first
        ?.let { return it.kind }

    return when {
        bakeryHints.any(key::contains) -> PlaceKind.BAKERY
        teaDrinkHints.any(key::contains) -> PlaceKind.TEA_DRINK
        supermarketHints.any(key::contains) -> PlaceKind.SUPERMARKET
        restaurantHints.any(key::contains) -> PlaceKind.RESTAURANT
        else -> PlaceKind.OTHER
    }
}

private val bakeryHints = listOf(
    "烘焙", "蛋糕店", "面包店", "糕点", "甜品烘焙", "bakery", "patisserie"
)

private fun compactPlaceHint(value: String): String = Normalizer
    .normalize(value.trim(), Normalizer.Form.NFKC)
    .lowercase(Locale.ROOT)
    .replace(Regex("[\\s·•_()（）【】\\[\\]{}'\"-]+"), "")

private val teaDrinkHints = listOf(
    "\u5976\u8336", "\u5496\u5561", "\u8336\u996e", "\u679c\u8336", "\u996e\u54c1", "\u9178\u5976",
    "coffee", "cafe"
)

private val supermarketHints = listOf(
    "\u8d85\u5e02", "\u4fbf\u5229\u5e97", "\u751f\u9c9c", "\u83dc\u5e02\u573a", "\u5546\u573a", "\u5356\u573a",
    "supermarket", "market", "mart"
)

private val restaurantHints = listOf(
    "\u9910", "\u996d", "\u9762", "\u7c89", "\u7c73\u7ebf", "\u98df\u5802", "\u706b\u9505", "\u70e4\u8089",
    "\u70e7\u70e4", "\u6c49\u5821", "\u62ab\u8428", "\u5c0f\u5403", "\u9ebb\u8fa3\u70eb", "\u997a", "\u9984\u9968",
    "\u5305\u5b50", "\u7ca5", "\u9e21", "\u9e2d", "\u9c7c", "\u867e", "restaurant"
)

package icu.freefeng.singleentry.data

import org.json.JSONObject
import java.nio.ByteBuffer
import java.util.Base64

/** Uses the project-scoped OpenList session for the community catalog. */
object PlaceCloudCatalogManager {
    private val client = CloudSubmissionClient()

    fun publish(place: Place, knownExistingKeys: Set<String>? = null): Result<Unit> = runCatching {
        val catalogPlace = shareableCatalogPlace(place) ?: return@runCatching
        if (PlaceCatalog.isBuiltIn(catalogPlace.name, catalogPlace.kind)) return@runCatching
        val currentKeys = knownExistingKeys ?: fetch().getOrThrow().mapTo(HashSet()) {
            canonicalPlaceKey(it.name, it.kind)
        }
        if (canonicalPlaceKey(catalogPlace.name, catalogPlace.kind) in currentKeys) return@runCatching

        val body = JSONObject().put("name", catalogPlace.name).put("kind", catalogPlace.kind.value)
            .put("source", "single-entry-community").toString().toByteArray(Charsets.UTF_8)
        client.upload("$CLOUD_PLACE_DIR/${encodeCatalogPlaceFileName(catalogPlace)}", body, "application/json", overwrite = true)
    }

    fun fetch(): Result<List<CatalogPlace>> = runCatching {
        client.listPlaceCatalogFiles().mapNotNull(::decodeCatalogPlaceFileName)
            .distinctBy { canonicalPlaceKey(it.name, it.kind) }
    }
}

internal fun shareableCatalogPlace(place: Place): CatalogPlace? {
    val name = canonicalPlaceName(place.name, place.kind)
    return catalogPlaceFromName(name, place.kind)
}

internal fun encodeCatalogPlaceFileName(place: CatalogPlace): String {
    val encoded = Base64.getUrlEncoder().withoutPadding().encodeToString(place.name.toByteArray(Charsets.UTF_8))
    return "place-${place.kind.value}-$encoded.json"
}

internal fun decodeCatalogPlaceFileName(fileName: String): CatalogPlace? {
    val match = cloudPlaceFilePattern.matchEntire(fileName) ?: return null
    val kind = PlaceKind.from(match.groupValues[1])
    if (kind == PlaceKind.OTHER) return null
    val name = runCatching {
        val bytes = Base64.getUrlDecoder().decode(match.groupValues[2])
        Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString()
    }.getOrNull() ?: return null
    return catalogPlaceFromName(canonicalPlaceName(name, kind), kind)
}

internal val cloudPlaceFilePattern = Regex("place-([a-z_]+)-([A-Za-z0-9_-]{3,340})\\.json")
private val privatePlaceLabels = setOf("家", "我家", "宿舍", "学校", "公司", "办公室")

private fun catalogPlaceFromName(name: String, kind: PlaceKind): CatalogPlace? =
    if (kind == PlaceKind.OTHER || name.length !in 1..80 || name in privatePlaceLabels || name.any(Char::isISOControl)) {
        null
    } else {
        CatalogPlace(name, kind, "云端常见地点")
    }

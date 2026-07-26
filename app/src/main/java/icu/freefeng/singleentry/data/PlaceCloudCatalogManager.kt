package icu.freefeng.singleentry.data

import android.util.Base64
import icu.freefeng.singleentry.BuildConfig
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * A tiny anonymous community catalog stored in the user's OpenList mount.
 * Each place has a deterministic file name, so uploads are idempotent and a
 * client can merge the catalog from one directory listing without downloading
 * hundreds of small files.
 */
object PlaceCloudCatalogManager {
    private const val BASE_URL = "https://pan.freefeng.icu"
    private const val CATALOG_DIR = "/lanzou/Myapp/single entry/cloud/place_catalog"

    fun publish(place: Place, knownExistingKeys: Set<String>? = null): Result<Unit> = runCatching {
        if (place.kind == PlaceKind.OTHER || place.name.isBlank()) return@runCatching
        val canonicalName = canonicalPlaceName(place.name, place.kind)
        val canonicalKey = canonicalPlaceKey(canonicalName, place.kind)
        if (PlaceCatalog.isBuiltIn(canonicalName, place.kind)) return@runCatching
        val existingKeys = knownExistingKeys ?: fetch().getOrNull()
            ?.mapTo(mutableSetOf()) { canonicalPlaceKey(it.name, it.kind) }
            .orEmpty()
        if (canonicalKey in existingKeys) return@runCatching
        ensureDirectory()
        val catalogPlace = CatalogPlace(canonicalName, place.kind, "用户添加")
        val bytes = JSONObject().apply {
            put("name", catalogPlace.name)
            put("kind", catalogPlace.kind.value)
            put("source", "single-entry-community")
        }.toString().toByteArray(Charsets.UTF_8)
        put("$CATALOG_DIR/${fileName(catalogPlace)}", bytes)
    }

    fun fetch(): Result<List<CatalogPlace>> = runCatching {
        val connection = (URL("$BASE_URL/api/fs/list").openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 12_000
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("User-Agent", "single-entry-android/${BuildConfig.VERSION_NAME}")
        }
        try {
            val request = JSONObject()
                .put("path", CATALOG_DIR)
                .put("password", "")
                .put("page", 1)
                .put("per_page", 5000)
                .put("refresh", false)
            connection.outputStream.use { it.write(request.toString().toByteArray(Charsets.UTF_8)) }
            val body = (if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val response = JSONObject(body)
            if (connection.responseCode !in 200..299 || response.optInt("code") != 200) {
                error("community place catalog unavailable")
            }
            val content = response.optJSONObject("data")?.optJSONArray("content")
                ?: return@runCatching emptyList()
            buildList {
                for (index in 0 until content.length()) {
                    decodeFileName(content.optJSONObject(index)?.optString("name").orEmpty())?.let(::add)
                }
            }
                .map { it.copy(name = canonicalPlaceName(it.name, it.kind)) }
                .distinctBy { canonicalPlaceKey(it.name, it.kind) }
        } finally {
            connection.disconnect()
        }
    }

    private fun put(path: String, bytes: ByteArray) {
        val connection = (URL("$BASE_URL/api/fs/put").openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 12_000
            requestMethod = "PUT"
            doOutput = true
            setFixedLengthStreamingMode(bytes.size)
            setRequestProperty("File-Path", encodePath(path))
            setRequestProperty("As-Task", "false")
            setRequestProperty("Overwrite", "true")
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("User-Agent", "single-entry-android/${BuildConfig.VERSION_NAME}")
        }
        try {
            connection.outputStream.use { it.write(bytes) }
            val body = (if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val response = runCatching { JSONObject(body) }.getOrNull()
            if (connection.responseCode !in 200..299 || response?.optInt("code") != 200) {
                error("community place upload unavailable")
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun ensureDirectory() {
        val connection = (URL("$BASE_URL/api/fs/mkdir").openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 8_000
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("User-Agent", "single-entry-android/${BuildConfig.VERSION_NAME}")
        }
        try {
            val request = JSONObject().put("path", CATALOG_DIR).put("password", "")
            connection.outputStream.use { it.write(request.toString().toByteArray(Charsets.UTF_8)) }
            // Existing directories are expected. Only a transport failure is
            // relevant; the following PUT remains the source of truth.
            (if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream)
                ?.close()
        } finally {
            connection.disconnect()
        }
    }

    private fun fileName(place: CatalogPlace): String {
        val name = Base64.encodeToString(
            place.name.toByteArray(Charsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
        return "place-${place.kind.value}-$name.json"
    }

    private fun decodeFileName(fileName: String): CatalogPlace? = runCatching {
        if (!fileName.startsWith("place-") || !fileName.endsWith(".json")) return null
        val payload = fileName.removePrefix("place-").removeSuffix(".json")
        val separator = payload.indexOf('-')
        if (separator <= 0) return null
        val kind = PlaceKind.from(payload.substring(0, separator))
        if (kind == PlaceKind.OTHER) return null
        val name = String(
            Base64.decode(payload.substring(separator + 1), Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING),
            Charsets.UTF_8
        ).trim()
        if (name.isBlank() || name.length > 80) return null
        CatalogPlace(name, kind, "用户添加 云端同步")
    }.getOrNull()

    private fun encodePath(path: String): String = URLEncoder.encode(path, "UTF-8")
        .replace("+", "%20")
        .replace("%2F", "/", ignoreCase = true)
}

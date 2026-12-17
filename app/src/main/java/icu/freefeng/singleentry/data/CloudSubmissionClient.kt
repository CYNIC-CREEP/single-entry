package icu.freefeng.singleentry.data

import kotlinx.coroutines.CancellationException
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder

internal data class CloudReply(val httpCode: Int, val body: String)
internal fun interface CloudSubmissionTransport {
    fun execute(method: String, url: String, headers: Map<String, String>, body: ByteArray?): CloudReply
}

/** Public no-password project account for submissions and updates, NOT an administrative account.
 * Its base directory is /lanzou/Myapp; API paths must be relative to that directory.
 * Tokens live only in memory and are never sent to a storage provider's download URL.
 */
internal class CloudSubmissionClient(
    private val transport: CloudSubmissionTransport = CloudSubmissionTransport { method, url, headers, body ->
        cloudHttpRequest(method, url, headers, body, connectTimeoutMillis = 4_000,
            readTimeoutMillis = if (method == "PUT") 35_000 else 5_000)
    }
) {
    private var token = ""

    private fun execute(method: String, url: String, headers: Map<String, String>, body: ByteArray?): CloudReply =
        try {
            transport.execute(method, url, headers, body)
        } catch (error: IOException) {
            throw CloudUnavailableException(error)
        }

    @Synchronized
    private fun sessionToken(): String {
        if (token.isNotBlank()) return token
        val reply = execute("POST", "$CLOUD_BASE/api/auth/login", emptyMap(),
            JSONObject().put("username", "myapp").put("password", "").toString().toByteArray(Charsets.UTF_8))
        val json = runCatching { JSONObject(reply.body) }.getOrNull()
        if (reply.httpCode !in 200..299 || json?.optInt("code") != 200) throw CloudUnavailableException()
        val fresh = json.optJSONObject("data")?.optString("token").orEmpty()
        if (fresh.isBlank() || fresh == "null" || fresh.any(Char::isWhitespace)) throw CloudUnavailableException()
        token = fresh
        return fresh
    }

    private fun request(
        method: String, endpoint: String, body: ByteArray,
        headers: Map<String, String> = emptyMap(),
        sharedBill: Boolean = false
    ): JSONObject {
        repeat(2) { index ->
            val usedToken = sessionToken()
            val reply = execute(method, "$CLOUD_BASE$endpoint", headers + ("Authorization" to usedToken), body)
            val json = runCatching { JSONObject(reply.body) }.getOrNull()
            val code = json?.optInt("code", 500)
            if (reply.httpCode in 200..299 && code == 200) return requireNotNull(json)
            if (reply.httpCode == 401 || reply.httpCode == 403 || code == 401 || code == 403) {
                synchronized(this) { if (token == usedToken) token = "" }
                if (index == 0) return@repeat
            }
            val message = json?.optString("message").orEmpty()
            if (reply.httpCode !in 200..299 || json == null) throw CloudUnavailableException()
            if (sharedBill) {
                if (method == "PUT" && message.contains("exists", ignoreCase = true)) {
                    error("同名共享账单已经存在，请换一个名称或密码")
                }
                if (endpoint == "/api/fs/get" && (code == 404 ||
                        message.contains("object not found", true) || message.contains("file not found", true))) {
                    error("账单名称或密码不正确，或共享账单已删除")
                }
                throw CloudUnavailableException()
            }
            // A missing individual record doesn't mean that all other records are inaccessible.
            if (endpoint == "/api/fs/get" && message.contains("object not found", true)) {
                error("未找到云端记录，请刷新后重试")
            }
            if (endpoint == "/api/fs/put" && (code == 401 || code == 403 || message.contains("permission", true))) {
                error(cloudSubmissionError(reply.httpCode, code, message))
            }
            throw CloudUnavailableException()
        }
        throw CloudUnavailableException()
    }

    /** An explicit entry checks its own directory. Never store an offline flag between attempts. */
    fun checkDirectory(directory: ProjectDirectory) {
        if (!metadata(directory.path).optBoolean("is_dir")) throw CloudUnavailableException()
    }

    private fun metadata(path: String, sharedBill: Boolean = false): JSONObject =
        request("POST", "/api/fs/get",
            JSONObject().put("path", path).put("password", "").toString().toByteArray(Charsets.UTF_8),
            sharedBill = sharedBill).optJSONObject("data") ?: throw CloudUnavailableException()

    fun resolveFontDownloadUrl(path: String): String {
        val relative = path.removePrefix("/lanzou/Myapp")
        require(Regex("/eat record/fonts/[A-Za-z0-9_-]+[.]ttf").matches(relative))
        return metadata(relative).optString("raw_url").also(::requireSecureCloudUrl)
    }

    fun resolveShareDownloadUrl(id: String): String {
        val url = metadata(sharePath(id), sharedBill = true).optString("raw_url")
        if (!isSecureCloudUrl(url)) throw CloudUnavailableException()
        return url
    }

    fun uploadShareLog(body: ByteArray) {
        val file = "${System.currentTimeMillis()}-${java.util.UUID.randomUUID()}.json"
        put("/single entry/cloud/logs/$file", body, "application/json", overwrite = false)
    }

    fun uploadShare(id: String, bytes: ByteArray, overwrite: Boolean) {
        put(sharePath(id), bytes, "application/octet-stream", overwrite, sharedBill = true)
    }

    fun removeShare(id: String) {
        val body = JSONObject().put("dir", CLOUD_SHARE_DIR)
            .put("names", org.json.JSONArray().put(sharePath(id).substringAfterLast('/')))
        request("POST", "/api/fs/remove", body.toString().toByteArray(Charsets.UTF_8), sharedBill = true)
    }

    private fun sharePath(id: String): String {
        require(shareIdPattern.matches(id))
        return "$CLOUD_SHARE_DIR/$id.seb"
    }

    fun upload(path: String, body: ByteArray, contentType: String, overwrite: Boolean = false) {
        require(path.startsWith("$CLOUD_FEEDBACK_DIR/") || path.startsWith("$CLOUD_LOG_DIR/") ||
            (path.startsWith("$CLOUD_PLACE_DIR/") && cloudPlaceFilePattern.matches(path.removePrefix("$CLOUD_PLACE_DIR/"))))
        require(path.split('/').none { it == ".." || '\\' in it })
        put(path, body, contentType, overwrite)
    }

    private fun put(path: String, body: ByteArray, contentType: String, overwrite: Boolean, sharedBill: Boolean = false) {
        request("PUT", "/api/fs/put", body, mapOf(
            "File-Path" to encodeCloudPath(path), "As-Task" to "false", "Overwrite" to overwrite.toString(),
            "Content-Type" to contentType
        ), sharedBill = sharedBill)
    }

    fun listPlaceCatalogFiles(): List<String> = buildList {
        val perPage = 200
        for (page in 1..25) {
            val parameters = JSONObject().put("path", CLOUD_PLACE_DIR).put("password", "")
                .put("page", page).put("per_page", perPage).put("refresh", false)
            val data = request("POST", "/api/fs/list", parameters.toString().toByteArray(Charsets.UTF_8))
                .optJSONObject("data") ?: throw CloudUnavailableException()
            val content = data.optJSONArray("content")
            val count = content?.length() ?: 0
            for (index in 0 until count) {
                val item = content?.optJSONObject(index) ?: continue
                if (!item.optBoolean("is_dir")) add(item.optString("name"))
            }
            if (count < perPage || page * perPage >= data.optInt("total", Int.MAX_VALUE)) return@buildList
        }
        error("云端地点目录超出可读取范围")
    }

    fun readProblem(remoteName: String): JSONObject {
        require(Regex("problem-[0-9]+-[a-fA-F0-9]{8}\\.json").matches(remoteName)) { "无效的反馈记录名称" }
        return readProjectJson("$CLOUD_FEEDBACK_DIR/$remoteName")
    }

    fun readUpdateManifest(): JSONObject = readProjectJson("/single entry/version.json")

    fun resolveReleaseDownloadUrl(path: String): String {
        val relative = lanzouReleaseRelativePath(path)
        return metadata(relative).optString("raw_url").also(::requireSecureCloudUrl)
    }

    private fun readProjectJson(path: String): JSONObject {
        val metadata = metadata(path)
        // The site's proxy works even when the backing storage CDN is slow/unreachable.
        val signature = metadata.optString("sign")
        val proxyUrl = "$CLOUD_BASE/p${encodeCloudPath("/lanzou/Myapp$path")}" +
            if (signature.isBlank()) "" else "?sign=${URLEncoder.encode(signature, "UTF-8")}"
        val proxy = try {
            transport.execute("GET", proxyUrl, emptyMap(), null)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        proxy?.projectPayload()?.let { return it }
        val raw = metadata.optString("raw_url")
        if (!isSecureCloudUrl(raw)) throw CloudUnavailableException()
        val reply = execute("GET", raw, emptyMap(), null)
        return reply.projectPayload() ?: throw CloudUnavailableException()
    }
}

private fun CloudReply.projectPayload(): JSONObject? {
    if (httpCode !in 200..299) return null
    return try {
        JSONObject(body.removePrefix("\uFEFF")).takeUnless { it.has("code") && it.has("message") && it.has("data") }
    } catch (_: JSONException) {
        null
    }
}

internal const val CLOUD_BASE = "https://pan.freefeng.icu"
internal const val CLOUD_FEEDBACK_DIR = "/single entry/cloud/反馈"
internal const val CLOUD_LOG_DIR = "/single entry/cloud/日志"
internal const val CLOUD_SHARE_DIR = "/single entry/cloud/shares"
private val shareIdPattern = Regex("[A-Za-z0-9_-]{43}")
internal const val CLOUD_PLACE_DIR = "/single entry/cloud/place_catalog"
internal fun encodeCloudPath(path: String): String = URLEncoder.encode(path, "UTF-8")
    .replace("+", "%20").replace("%2F", "/", ignoreCase = true)

internal fun lanzouReleaseRelativePath(path: String): String {
    val relative = path.removePrefix("/lanzou/Myapp")
    require(relative.startsWith("/single entry/apk/") &&
        Regex("[A-Za-z0-9._-]+\\.apk").matches(relative.removePrefix("/single entry/apk/"))) {
        "无效的项目安装包路径"
    }
    return relative
}

internal fun isSecureCloudUrl(value: String): Boolean {
    val uri = try { URI(value) } catch (_: java.net.URISyntaxException) { return false }
    return uri.scheme.equals("https", true) && !uri.host.isNullOrBlank() && uri.rawUserInfo == null
}

private fun requireSecureCloudUrl(value: String) {
    require(isSecureCloudUrl(value)) { "云端地址必须使用安全连接" }
}

internal fun cloudHttpRequest(
    method: String,
    url: String,
    headers: Map<String, String>,
    body: ByteArray?,
    connectTimeoutMillis: Int = 15_000,
    readTimeoutMillis: Int = 35_000,
    checkActive: () -> Unit = {}
): CloudReply {
    var target = url
    repeat(4) {
        checkActive()
        requireSecureCloudUrl(target)
        val connection = (URL(target).openConnection() as HttpURLConnection).apply {
            connectTimeout = connectTimeoutMillis
            readTimeout = readTimeoutMillis
            requestMethod = method
            instanceFollowRedirects = false
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("User-Agent", "single-entry-android")
            headers.forEach { (name, value) -> setRequestProperty(name, value) }
            if (body != null) { doOutput = true; setFixedLengthStreamingMode(body.size) }
        }
        try {
            if (body != null) connection.outputStream.use { it.write(body) }
            val code = connection.responseCode
            checkActive()
            if (code in listOf(301, 302, 303, 307, 308) && method == "GET" && headers["Authorization"] == null) {
                target = URL(URL(target), connection.getHeaderField("Location") ?: error("反馈下载地址无效")).toString()
            } else {
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val text = stream?.bufferedReader(Charsets.UTF_8)?.use { reader ->
                    val result = StringBuilder()
                    val buffer = CharArray(4096)
                    while (true) {
                        checkActive()
                        val count = reader.read(buffer)
                        if (count < 0) break
                        check(result.length + count <= 512_000) { "反馈响应过大" }
                        result.append(buffer, 0, count)
                    }
                    result.toString()
                }.orEmpty()
                return CloudReply(code, text)
            }
        } finally { connection.disconnect() }
    }
    error("反馈下载重定向过多")
}

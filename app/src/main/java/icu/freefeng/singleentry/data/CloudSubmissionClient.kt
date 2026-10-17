package icu.freefeng.singleentry.data

import org.json.JSONObject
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
    private val transport: CloudSubmissionTransport = CloudSubmissionTransport(::cloudHttpRequest)
) {
    private var token = ""

    @Synchronized
    private fun sessionToken(): String {
        if (token.isNotBlank()) return token
        val reply = transport.execute("POST", "$CLOUD_BASE/api/auth/login", emptyMap(),
            JSONObject().put("username", "myapp").put("password", "").toString().toByteArray(Charsets.UTF_8))
        val json = runCatching { JSONObject(reply.body) }.getOrNull()
        check(reply.httpCode in 200..299 && json?.optInt("code") == 200) { "反馈服务连接失败，请联系作者检查提交账户" }
        token = json?.optJSONObject("data")?.optString("token").orEmpty()
        check(token.isNotBlank()) { "反馈服务未返回有效会话" }
        return token
    }

    private fun request(method: String, endpoint: String, body: ByteArray, headers: Map<String, String> = emptyMap()): JSONObject {
        repeat(2) { index ->
            val usedToken = sessionToken()
            val reply = transport.execute(method, "$CLOUD_BASE$endpoint", headers + ("Authorization" to usedToken), body)
            val json = runCatching { JSONObject(reply.body) }.getOrNull()
            val code = json?.optInt("code", 500)
            if (reply.httpCode in 200..299 && code == 200) return requireNotNull(json)
            if (index == 0 && (reply.httpCode == 401 || code == 401 || reply.httpCode == 403 || code == 403)) {
                synchronized(this) { if (token == usedToken) token = "" }
            } else error(cloudSubmissionError(reply.httpCode, code, json?.optString("message").orEmpty()))
        }
        error("反馈服务会话失效，请稍后重试")
    }

    fun upload(path: String, body: ByteArray, contentType: String, overwrite: Boolean = false) {
        require(path.startsWith("$CLOUD_FEEDBACK_DIR/") || path.startsWith("$CLOUD_LOG_DIR/"))
        require(path.split('/').none { it == ".." || '\\' in it })
        request("PUT", "/api/fs/put", body, mapOf(
            "File-Path" to encodeCloudPath(path), "As-Task" to "false", "Overwrite" to overwrite.toString(),
            "Content-Type" to contentType
        ))
    }

    fun readProblem(remoteName: String): JSONObject {
        require(Regex("problem-[0-9]+-[a-fA-F0-9]{8}\\.json").matches(remoteName)) { "无效的反馈记录名称" }
        return readProjectJson("$CLOUD_FEEDBACK_DIR/$remoteName")
    }

    fun readUpdateManifest(): JSONObject = readProjectJson("/single entry/version.json")

    fun resolveReleaseDownloadUrl(path: String): String {
        val relative = path.removePrefix("/lanzou/Myapp")
        require(relative.startsWith("/single entry/apk/") &&
            Regex("[A-Za-z0-9._-]+\\.apk").matches(relative.removePrefix("/single entry/apk/"))) {
            "无效的项目安装包路径"
        }
        val metadata = request("POST", "/api/fs/get",
            JSONObject().put("path", relative).put("password", "").toString().toByteArray(Charsets.UTF_8))
            .optJSONObject("data") ?: error("无法读取安装包信息")
        return metadata.optString("raw_url").also(::requireSecureCloudUrl)
    }

    private fun readProjectJson(path: String): JSONObject {
        val metadata = request("POST", "/api/fs/get",
            JSONObject().put("path", path).put("password", "").toString().toByteArray(Charsets.UTF_8))
            .optJSONObject("data") ?: error("无法读取历史反馈")
        // The site's proxy works even when the backing storage CDN is slow/unreachable.
        val signature = metadata.optString("sign")
        val proxyUrl = "$CLOUD_BASE/p${encodeCloudPath("/lanzou/Myapp$path")}" +
            if (signature.isBlank()) "" else "?sign=${URLEncoder.encode(signature, "UTF-8")}"
        val proxy = runCatching { transport.execute("GET", proxyUrl, emptyMap(), null) }.getOrNull()
        if (proxy != null && proxy.httpCode in 200..299) return JSONObject(proxy.body)
        val raw = metadata.optString("raw_url")
        requireSecureCloudUrl(raw)
        val reply = transport.execute("GET", raw, emptyMap(), null)
        check(reply.httpCode in 200..299) { "无法下载反馈状态，请稍后刷新" }
        return JSONObject(reply.body)
    }
}

internal const val CLOUD_BASE = "https://pan.freefeng.icu"
internal const val CLOUD_FEEDBACK_DIR = "/single entry/cloud/反馈"
internal const val CLOUD_LOG_DIR = "/single entry/cloud/日志"
internal fun encodeCloudPath(path: String): String = URLEncoder.encode(path, "UTF-8")
    .replace("+", "%20").replace("%2F", "/", ignoreCase = true)

private fun requireSecureCloudUrl(value: String) {
    val uri = URI(value)
    require(uri.scheme.equals("https", true) && !uri.host.isNullOrBlank() && uri.rawUserInfo == null) { "反馈地址必须使用安全连接" }
}

private fun cloudHttpRequest(method: String, url: String, headers: Map<String, String>, body: ByteArray?): CloudReply {
    var target = url
    repeat(4) {
        requireSecureCloudUrl(target)
        val connection = (URL(target).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 35_000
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
            if (code in listOf(301, 302, 303, 307, 308) && method == "GET" && headers["Authorization"] == null) {
                target = URL(URL(target), connection.getHeaderField("Location") ?: error("反馈下载地址无效")).toString()
            } else {
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val text = stream?.bufferedReader(Charsets.UTF_8)?.use { reader ->
                    val result = StringBuilder()
                    val buffer = CharArray(4096)
                    while (true) {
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

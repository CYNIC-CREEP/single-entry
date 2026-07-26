package icu.freefeng.singleentry.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val notes: String,
    val publishedAt: String
)

object UpdateChecker {
    private const val OPENLIST_BASE_URL = "https://pan.freefeng.icu"
    const val MANIFEST_PATH = "/lanzou/Myapp/single entry/version.json"

    suspend fun fetch(): Result<UpdateInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val manifestRawUrl = resolveRawUrl(MANIFEST_PATH)
            val json = JSONObject(downloadText(manifestRawUrl))
            val apkUrl = if (json.has("apkPath")) {
                resolveRawUrl(json.getString("apkPath"))
            } else {
                json.getString("apkUrl")
            }
            UpdateInfo(
                versionCode = json.getInt("versionCode"),
                versionName = json.getString("versionName"),
                apkUrl = apkUrl,
                notes = json.optString("notes", "有一个更可爱的新版等你来用。"),
                publishedAt = json.optString("publishedAt", "")
            )
        }
    }

    private fun resolveRawUrl(path: String): String {
        val connection = (URL("$OPENLIST_BASE_URL/api/fs/get").openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "single-entry-android")
        }
        return try {
            val request = JSONObject().put("path", path).put("password", "").toString()
            connection.outputStream.use { it.write(request.toByteArray(Charsets.UTF_8)) }
            if (connection.responseCode !in 200..299) error("OpenList 返回 ${connection.responseCode}")
            val response = JSONObject(connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
            if (response.optInt("code") != 200) error(response.optString("message", "文件不可用"))
            response.optJSONObject("data")?.optString("raw_url")
                ?.takeIf { it.isNotBlank() }
                ?: error("没有可用的下载地址")
        } finally {
            connection.disconnect()
        }
    }

    private fun downloadText(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            requestMethod = "GET"
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "single-entry-android")
        }
        return try {
            if (connection.responseCode !in 200..299) error("下载版本信息失败：${connection.responseCode}")
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}

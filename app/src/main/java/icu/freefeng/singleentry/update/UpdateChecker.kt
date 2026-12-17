package icu.freefeng.singleentry.update

import icu.freefeng.singleentry.data.CLOUD_BASE
import icu.freefeng.singleentry.data.CloudSubmissionClient
import icu.freefeng.singleentry.data.CloudSubmissionTransport
import icu.freefeng.singleentry.data.cloudHttpRequest
import icu.freefeng.singleentry.data.lanzouReleaseRelativePath
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.URI

private val stableUpdateVersionPattern = Regex("""\d+\.\d+\.\d+""")
private val apkFilenamePattern = Regex("""[A-Za-z0-9_-][A-Za-z0-9._-]*\.apk""")

private const val BAIDU_PROJECT = "/24.Personal/3_SingleEntry"
internal const val BAIDU_RELEASE_PAGE_URL = "$CLOUD_BASE$BAIDU_PROJECT"
private const val GITHUB_REPOSITORY = "CYNIC-CREEP/single-entry"
internal const val GITHUB_PROJECT_URL = "https://github.com/$GITHUB_REPOSITORY"
private const val GITHUB_RELEASE_API = "https://api.github.com/repos/$GITHUB_REPOSITORY/releases/latest"
private const val DEFAULT_NOTES = "有一个更可爱的新版等你来用。"

internal fun isStableUpdateVersion(name: String): Boolean = stableUpdateVersionPattern.matches(name)

data class UpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val notes: String,
    val publishedAt: String
)

object UpdateChecker {
    internal suspend fun fetch(currentVersionCode: Int): Result<UpdateInfo?> =
        withContext(Dispatchers.IO) {
            val context = currentCoroutineContext()
            fetchFromUpdateSources(currentVersionCode) { method, url, headers, body ->
                cloudHttpRequest(
                    method, url, headers, body,
                    connectTimeoutMillis = 4_000,
                    readTimeoutMillis = 5_000,
                    checkActive = { context.ensureActive() }
                )
            }
        }
}

internal suspend fun fetchFromUpdateSources(
    currentVersionCode: Int,
    transport: CloudSubmissionTransport
): Result<UpdateInfo?> {
    val context = currentCoroutineContext()
    val checkedTransport = CloudSubmissionTransport { method, url, headers, body ->
        context.ensureActive()
        transport.execute(method, url, headers, body).also { context.ensureActive() }
    }
    val sources = listOf(
        { fetchBaidu(checkedTransport, currentVersionCode) },
        { fetchLanzou(CloudSubmissionClient(checkedTransport), currentVersionCode) },
        { fetchGitHub(checkedTransport) }
    )
    var usableSource = false
    var unavailableDownload: UpdateDownloadUnavailable? = null
    for (fetch in sources) {
        context.ensureActive()
        val info = try {
            fetch()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: UpdateDownloadUnavailable) {
            unavailableDownload = error
            continue
        } catch (_: Exception) {
            continue
        }
        if (info != null && info.versionCode > currentVersionCode) return Result.success(info)
        usableSource = true
    }
    context.ensureActive()
    unavailableDownload?.let { return Result.failure(it) }
    return if (usableSource) Result.success(null)
    else Result.failure(IllegalStateException("暂时无法检查更新"))
}

private class UpdateDownloadUnavailable(cause: Exception) :
    IllegalStateException("已发现新版本，但暂时无法获取安装包", cause)

private inline fun resolveNewUpdateDownload(resolve: () -> String): String =
    try {
        resolve()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        throw UpdateDownloadUnavailable(error)
    }

private fun fetchLanzou(client: CloudSubmissionClient, currentVersionCode: Int): UpdateInfo? {
    val manifest = client.readUpdateManifest()
    val versionName = manifest.stableVersionName()
    val versionCode = manifest.versionCode()
    val apkUrl = if (manifest.has("apkPath")) {
        val relativePath = lanzouReleaseRelativePath(manifest.getString("apkPath"))
        if (versionCode <= currentVersionCode) return null
        resolveNewUpdateDownload { client.resolveReleaseDownloadUrl(relativePath) }
    } else {
        val directUrl = manifest.getString("apkUrl").also(::requireHttpsUpdateUrl)
        if (versionCode <= currentVersionCode) return null
        directUrl
    }
    return UpdateInfo(versionCode, versionName, apkUrl, manifest.updateNotes(), manifest.optString("publishedAt", ""))
}

private fun fetchBaidu(transport: CloudSubmissionTransport, currentVersionCode: Int): UpdateInfo? {
    val manifestUrl = transport.baiduDownloadUrl("$BAIDU_PROJECT/update.json")
    val manifest = transport.getJson(manifestUrl)
    val versionName = manifest.stableVersionName()
    val versionCode = manifest.versionCode()
    val apkPath = manifest.getString("apkPath")
    val apkDirectory = "$BAIDU_PROJECT/$versionName/apk/"
    require(apkPath.startsWith(apkDirectory) && apkFilenamePattern.matches(apkPath.removePrefix(apkDirectory)))
    if (versionCode <= currentVersionCode) return null
    val apkUrl = resolveNewUpdateDownload { transport.baiduDownloadUrl(apkPath) }
    return UpdateInfo(versionCode, versionName, apkUrl, manifest.updateNotes(), manifest.optString("publishedAt", ""))
}

private fun fetchGitHub(transport: CloudSubmissionTransport): UpdateInfo? {
    // GitHub is the last public source. Network blocks should finish the manual check quietly.
    // A previously confirmed but unavailable newer APK still wins over this result.
    val reply = try {
        transport.execute("GET", GITHUB_RELEASE_API, mapOf("Accept" to "application/vnd.github+json"), null)
    } catch (_: IOException) {
        return null
    }
    if (reply.httpCode !in 200..299) return null
    val release = JSONObject(reply.body)
    require(!release.optBoolean("draft") && !release.optBoolean("prerelease"))
    val tag = release.getString("tag_name")
    val versionName = tag.removePrefix("v")
    require(isStableUpdateVersion(versionName))

    val apkPattern = Regex("""single-entry-v${Regex.escape(versionName)}-build([1-9]\d*)\.apk""")
    val assets = release.getJSONArray("assets")
    val matchingApk = (0 until assets.length()).mapNotNull { index ->
        val asset = assets.optJSONObject(index) ?: return@mapNotNull null
        val size = asset.opt("size")?.toString()?.toLongOrNull() ?: return@mapNotNull null
        if (asset.optString("state") != "uploaded" || size <= 0) return@mapNotNull null
        val name = asset.optString("name")
        val versionCode = apkPattern.matchEntire(name)?.groupValues?.get(1)?.toIntOrNull()
            ?: return@mapNotNull null
        val downloadUrl = asset.optString("browser_download_url")
        val uri = runCatching { requireHttpsUpdateUrl(downloadUrl) }.getOrNull() ?: return@mapNotNull null
        val expectedPath = "/$GITHUB_REPOSITORY/releases/download/$tag/$name"
        if (!uri.host.equals("github.com", true) || uri.port !in listOf(-1, 443) ||
            !uri.rawPath.equals(expectedPath, true) || uri.rawQuery != null || uri.rawFragment != null
        ) return@mapNotNull null
        UpdateInfo(
            versionCode,
            versionName,
            downloadUrl,
            release.optString("body").ifBlank { DEFAULT_NOTES },
            release.optString("published_at").substringBefore('T')
        )
    }.maxByOrNull(UpdateInfo::versionCode)
    return requireNotNull(matchingApk)
}

private fun CloudSubmissionTransport.baiduDownloadUrl(path: String): String {
    val body = JSONObject().put("path", path).put("password", "").toString().toByteArray(Charsets.UTF_8)
    val reply = execute("POST", "$CLOUD_BASE/api/fs/get", emptyMap(), body)
    require(reply.httpCode in 200..299)
    val response = JSONObject(reply.body)
    require(response.getInt("code") == 200)
    val file = response.getJSONObject("data")
    require(file.opt("is_dir") == false && file.optLong("size") > 0L)
    return file.getString("raw_url").also(::requireHttpsUpdateUrl)
}

private fun CloudSubmissionTransport.getJson(url: String, headers: Map<String, String> = emptyMap()): JSONObject {
    val reply = execute("GET", url, headers, null)
    require(reply.httpCode in 200..299)
    return JSONObject(reply.body)
}

private fun JSONObject.stableVersionName(): String = getString("versionName").also {
    require(isStableUpdateVersion(it)) { "正式更新渠道暂不可用，请稍后再试" }
}

private fun JSONObject.versionCode(): Int =
    requireNotNull(opt("versionCode")?.toString()?.toIntOrNull()?.takeIf { it > 0 })

private fun JSONObject.updateNotes(): String {
    val lines = optJSONArray("notes")
    return if (lines == null) optString("notes").ifBlank { DEFAULT_NOTES }
    else (0 until lines.length()).mapNotNull { lines.opt(it) as? String }
        .joinToString("\n").ifBlank { DEFAULT_NOTES }
}

private fun requireHttpsUpdateUrl(value: String): URI = URI(value).also { uri ->
    require(uri.scheme.equals("https", true) && !uri.host.isNullOrBlank() && uri.rawUserInfo == null)
}

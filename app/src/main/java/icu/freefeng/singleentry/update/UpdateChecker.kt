package icu.freefeng.singleentry.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import icu.freefeng.singleentry.data.CloudSubmissionClient
import java.net.URI

private val stableUpdateVersionPattern = Regex("""\d+\.\d+\.\d+""")

internal fun isStableUpdateVersion(name: String): Boolean = stableUpdateVersionPattern.matches(name)

data class UpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val notes: String,
    val publishedAt: String
)

object UpdateChecker {
    const val MANIFEST_PATH = "/lanzou/Myapp/single entry/version.json"

    suspend fun fetch(): Result<UpdateInfo> = withContext(Dispatchers.IO) {
        runCatching {
            // Same public, no-password session as feedback. Never use an owner account
            // or change the local ledger/profile when accessing the project drive.
            val client = CloudSubmissionClient()
            val json = client.readUpdateManifest()
            val versionName = json.getString("versionName")
            require(isStableUpdateVersion(versionName)) { "正式更新渠道暂不可用，请稍后再试" }
            val apkUrl = if (json.has("apkPath")) {
                client.resolveReleaseDownloadUrl(json.getString("apkPath"))
            } else {
                json.getString("apkUrl").also {
                    val uri = URI(it)
                    require(uri.scheme.equals("https", true) && !uri.host.isNullOrBlank() && uri.rawUserInfo == null)
                }
            }
            UpdateInfo(
                versionCode = json.getInt("versionCode"),
                versionName = versionName,
                apkUrl = apkUrl,
                notes = json.optString("notes", "有一个更可爱的新版等你来用。"),
                publishedAt = json.optString("publishedAt", "")
            )
        }
    }

}

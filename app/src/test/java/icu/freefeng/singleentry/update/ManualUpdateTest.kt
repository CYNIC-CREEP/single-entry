package icu.freefeng.singleentry.update

import icu.freefeng.singleentry.data.CLOUD_BASE
import icu.freefeng.singleentry.data.CloudReply
import icu.freefeng.singleentry.data.CloudSubmissionTransport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

private const val ARCHIVE = "/24.Personal/3_SingleEntry"
private const val ARCHIVE_APK_PATH = "$ARCHIVE/1.5.0/apk/single-entry-v1.5.0-build42.apk"
private const val ARCHIVE_MANIFEST_URL = "$CLOUD_BASE/p/baidu/update.json"
private const val ARCHIVE_APK_URL = "$CLOUD_BASE/p/baidu/single-entry-v1.5.0-build42.apk"
private const val MIRROR_APK_URL = "$CLOUD_BASE/p/lanzou/single-entry-release.apk"
private const val GITHUB_API = "https://api.github.com/repos/CYNIC-CREEP/single-entry/releases/latest"
private const val RELEASE_ASSET = "single-entry-v1.5.1-build43.apk"
private const val GITHUB_APK = "https://github.com/CYNIC-CREEP/single-entry/releases/download/v1.5.1/$RELEASE_ASSET"

class ManualUpdateTest {
    @Test fun baiduNewVersionWinsWithoutLookingAtLanzouOrGitHub() = runBlocking {
        val wire = UpdateServer()
        val update = requireNotNull(fetchFromUpdateSources(41, wire).getOrThrow())

        assertEquals(42, update.versionCode)
        assertEquals(ARCHIVE_APK_URL, update.apkUrl)
        assertEquals("第一条\n第二条", update.notes)
        assertEquals(listOf("Baidu"), wire.sources)
    }

    @Test fun currentBaiduVersionFallsBackToLanzou() = runBlocking {
        val wire = UpdateServer().apply { mirrorCode = 43 }
        val update = requireNotNull(fetchFromUpdateSources(42, wire).getOrThrow())

        assertEquals(43, update.versionCode)
        assertEquals(MIRROR_APK_URL, update.apkUrl)
        assertEquals("蓝奏云摘要", update.notes)
        assertEquals(listOf("Baidu", "Lanzou"), wire.sources)
    }

    @Test fun rejectedBaiduPathDoesNotOpenEmbeddedGitHubUrlBeforeLanzou() = runBlocking {
        val wire = UpdateServer().apply {
            archivePath = "$ARCHIVE/1.5.0/apk/../single-entry.apk"
        }
        val update = requireNotNull(fetchFromUpdateSources(42, wire).getOrThrow())

        assertEquals(43, update.versionCode)
        assertEquals(GITHUB_APK, update.apkUrl)
        assertEquals("2026-11-30", update.publishedAt)
        assertEquals(listOf("Baidu", "Lanzou", "GitHub"), wire.sources)
        assertFalse(wire.metadataPaths.contains(wire.archivePath))
    }

    @Test fun currentAndOlderOpenListManifestsCountWithoutLookingUpTheirApks() = runBlocking {
        val wire = UpdateServer().apply {
            mirrorCode = 41
            apkMetadataOffline = true
            githubOffline = true
        }

        assertNull(fetchFromUpdateSources(42, wire).getOrThrow())
        assertEquals(listOf("$ARCHIVE/update.json", "/single entry/version.json"), wire.metadataPaths)
        assertEquals(listOf("Baidu", "Lanzou", "GitHub"), wire.sources)
    }

    @Test fun baiduMetadataMustIdentifyDownloadableFiles() = runBlocking {
        val directoryManifest = UpdateServer().apply { archiveManifestDirectory = true }
        val directoryApk = UpdateServer().apply { archiveApkDirectory = true }

        for (wire in listOf(directoryManifest, directoryApk)) {
            val update = requireNotNull(fetchFromUpdateSources(41, wire).getOrThrow())
            assertEquals(MIRROR_APK_URL, update.apkUrl)
            assertEquals(listOf("Baidu", "Lanzou"), wire.sources)
        }
    }

    @Test fun unavailableGitHubIsSilentWhenEitherMirrorIsCurrent() = runBlocking {
        val wire = UpdateServer().apply { githubOffline = true }

        assertNull(fetchFromUpdateSources(42, wire).getOrThrow())
        assertEquals(listOf("Baidu", "Lanzou", "GitHub"), wire.sources)
    }

    @Test fun unavailableOpenListFallsBackToGitHub() = runBlocking {
        val wire = UpdateServer().apply { openListOffline = true }

        val update = requireNotNull(fetchFromUpdateSources(42, wire).getOrThrow())

        assertEquals(GITHUB_APK, update.apkUrl)
        assertEquals(listOf("Baidu", "Lanzou", "GitHub"), wire.sources)
    }

    @Test fun unavailableNewerApkIsNotReportedAsCurrentRelease() = runBlocking {
        val wire = UpdateServer().apply {
            apkMetadataOffline = true
            mirrorCode = 41
            githubOffline = true
        }

        val result = fetchFromUpdateSources(41, wire)

        assertTrue(result.isFailure)
        assertEquals("已发现新版本，但暂时无法获取安装包", result.exceptionOrNull()?.message)
        assertEquals(listOf("Baidu", "Lanzou", "GitHub"), wire.sources)
    }

    @Test fun blockedGitHubAfterOpenListOutageShowsCurrentVersion() = runBlocking {
        val wire = UpdateServer().apply {
            openListOffline = true
            githubOffline = true
        }
        assertNull(fetchFromUpdateSources(42, wire).getOrThrow())
        assertEquals(listOf("Baidu", "Lanzou", "GitHub"), wire.sources)

        val blocked = UpdateServer().apply {
            openListOffline = true
            githubStatus = 403
        }
        assertNull(fetchFromUpdateSources(42, blocked).getOrThrow())
        assertEquals(listOf("Baidu", "Lanzou", "GitHub"), blocked.sources)
    }

    @Test fun invalidGitHubPayloadIsNotAConfirmedUpToDateResultWhenMirrorsFailed() = runBlocking {
        val wire = UpdateServer().apply {
            openListOffline = true
            github = JSONObject()
        }
        assertTrue(fetchFromUpdateSources(42, wire).isFailure)
    }

    @Test fun prereleasesAndUnverifiableAssetsDoNotOfferUpdates() = runBlocking {
        val rejectedReleases = listOf(
            githubRelease().put("prerelease", true),
            githubRelease().put("draft", true),
            githubRelease().put("tag_name", "v1.5.1beta1"),
            githubRelease(name = "single-entry-v1.5.1.apk"),
            githubRelease(assetState = "new"),
            githubRelease(assetSize = 0),
            githubRelease(assetSize = -1),
            githubRelease(url = "https://other.example.test/$RELEASE_ASSET"),
            githubRelease(url = "https://github.com/another/project/releases/download/v1.5.1/$RELEASE_ASSET")
        )
        for (release in rejectedReleases) {
            val wire = UpdateServer().apply { github = release }
            assertNull(fetchFromUpdateSources(42, wire).getOrThrow())
        }
        assertNull(fetchFromUpdateSources(43, UpdateServer()).getOrThrow())
    }

    @Test fun cancelledLanzouReadDoesNotRetryStorageOrAdvanceToGitHub() = runBlocking {
        val wire = UpdateServer().apply { cancelMirrorRead = true }
        val result = runCatching { fetchFromUpdateSources(42, wire) }

        assertTrue(result.exceptionOrNull() is CancellationException)
        assertEquals(listOf("Baidu", "Lanzou"), wire.sources)
        assertFalse(wire.mirrorStorageRequested)
    }
}

private class UpdateServer : CloudSubmissionTransport {
    val sources = mutableListOf<String>()
    val metadataPaths = mutableListOf<String>()
    var archivePath = ARCHIVE_APK_PATH
    var mirrorCode = 42
    var github = githubRelease()
    var openListOffline = false
    var apkMetadataOffline = false
    var archiveManifestDirectory = false
    var archiveApkDirectory = false
    var githubOffline = false
    var githubStatus = 200
    var cancelMirrorRead = false
    var mirrorStorageRequested = false

    override fun execute(method: String, url: String, headers: Map<String, String>, body: ByteArray?): CloudReply {
        when (url) {
            "$CLOUD_BASE/api/fs/get" -> {
                assertEquals("POST", method)
                val path = JSONObject(requireNotNull(body).toString(Charsets.UTF_8)).getString("path")
                metadataPaths += path
                if (apkMetadataOffline && "/apk/" in path) throw IOException("APK metadata unavailable")
                if (path.startsWith(ARCHIVE)) {
                    assertTrue(headers.isEmpty())
                    if (path == "$ARCHIVE/update.json") {
                        sources += "Baidu"
                        if (openListOffline) throw IOException("OpenList unavailable")
                        return metadata(ARCHIVE_MANIFEST_URL, isDirectory = archiveManifestDirectory)
                    }
                    assertEquals(ARCHIVE_APK_PATH, path)
                    return metadata(ARCHIVE_APK_URL, isDirectory = archiveApkDirectory)
                }
                assertEquals("session", headers["Authorization"])
                return if (path == "/single entry/version.json") metadata("$CLOUD_BASE/storage/version.json")
                else metadata(MIRROR_APK_URL)
            }
            "$CLOUD_BASE/api/auth/login" -> {
                sources += "Lanzou"
                if (openListOffline) throw IOException("OpenList unavailable")
                return metadataWithData(JSONObject().put("token", "session"))
            }
            ARCHIVE_MANIFEST_URL -> {
                assertEquals("GET", method)
                assertTrue(headers.isEmpty())
                return jsonReply(
                    JSONObject().put("versionName", "1.5.0")
                        .put("versionCode", 42)
                        .put("notes", JSONArray(listOf("第一条", "第二条")))
                        .put("apkPath", archivePath)
                        .put("apkUrl", GITHUB_APK)
                )
            }
            "$CLOUD_BASE/p/lanzou/Myapp/single%20entry/version.json" -> {
                assertTrue(headers.isEmpty())
                if (cancelMirrorRead) throw CancellationException("manual check cancelled")
                return jsonReply(
                    JSONObject().put("versionName", if (mirrorCode > 42) "1.5.1" else "1.5.0")
                        .put("versionCode", mirrorCode)
                        .put("notes", "蓝奏云摘要")
                        .put("apkPath", "/single entry/apk/single-entry-release.apk")
                )
            }
            "$CLOUD_BASE/storage/version.json" -> {
                mirrorStorageRequested = true
                throw AssertionError("Cancelled request followed the raw fallback")
            }
            GITHUB_API -> {
                sources += "GitHub"
                assertEquals("GET", method)
                assertEquals(mapOf("Accept" to "application/vnd.github+json"), headers)
                if (githubOffline) throw IOException("GitHub unreachable")
                if (githubStatus != 200) return CloudReply(githubStatus, "")
                return jsonReply(github)
            }
            else -> throw AssertionError("Unexpected request $method $url")
        }
    }

    private fun metadata(url: String, isDirectory: Boolean = false): CloudReply =
        metadataWithData(JSONObject().put("raw_url", url).put("is_dir", isDirectory).put("size", 18_000_000))

    private fun metadataWithData(data: JSONObject): CloudReply =
        jsonReply(JSONObject().put("code", 200).put("data", data))
}

private fun jsonReply(payload: JSONObject) = CloudReply(200, payload.toString())

private fun githubRelease(
    name: String = RELEASE_ASSET,
    url: String = GITHUB_APK,
    assetState: String = "uploaded",
    assetSize: Int = 18_000_000
): JSONObject =
    JSONObject().put("tag_name", "v1.5.1").put("draft", false).put("prerelease", false)
        .put("published_at", "2026-11-30T08:30:54Z")
        .put("assets", JSONArray().put(
            JSONObject().put("name", name).put("browser_download_url", url)
                .put("state", assetState).put("size", assetSize)
        ))

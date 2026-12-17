package icu.freefeng.singleentry.data

import java.io.ByteArrayInputStream
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ProjectCloudServiceTest {
    private val session = CloudReply(200, """{"code":200,"data":{"token":"test-session"}}""")
    private val directory = CloudReply(200, """{"code":200,"data":{"is_dir":true}}""")
    private val id = SharedBillManager.shareIdForCredentials("十二月", "test-only")
    private val fontPath = "/lanzou/Myapp/eat record/fonts/Yozai-Regular.ttf"

    @Test fun unavailableDirectoryCanRecoverWithoutRestartAndDoesNotDisableOtherFeatures() = runBlocking {
        var failure: CloudReply? = null
        var offline = true
        val client = CloudSubmissionClient { _, url, headers, body ->
            if (offline) throw IOException("temporary network details")
            if (url.endsWith("/api/auth/login")) session
            else {
                assertEquals("test-session", headers["Authorization"])
                val path = JSONObject(requireNotNull(body).toString(Charsets.UTF_8)).getString("path")
                if (path == CLOUD_FEEDBACK_DIR) failure ?: directory else directory
            }
        }
        assertFalse(client.directoryAvailable(ProjectDirectory.FEEDBACK))
        offline = false
        for (badReply in listOf(
            CloudReply(503, "unavailable"), CloudReply(200, "<html>expired</html>"),
            CloudReply(200, """{"code":500,"message":"upstream unavailable"}"""),
            CloudReply(200, """{"code":200,"data":{}}""")
        )) {
            failure = badReply
            assertFalse(client.directoryAvailable(ProjectDirectory.FEEDBACK))
            assertTrue(client.directoryAvailable(ProjectDirectory.SHARES))
        }
        failure = null
        assertTrue(client.directoryAvailable(ProjectDirectory.FEEDBACK))
        assertTrue(client.directoryAvailable(ProjectDirectory.CONTRIBUTIONS))
    }

    @Test fun apiFailureAfterOpeningIsReportedWithoutRawErrorsAndRetriedOnUserAction() {
        var fail = false
        val client = CloudSubmissionClient { _, url, _, _ ->
            when {
                url.endsWith("/api/auth/login") -> session
                fail -> throw IOException("sensitive gateway details")
                else -> directory
            }
        }
        client.checkDirectory(ProjectDirectory.SHARES)
        fail = true
        listOf<() -> Unit>(
            { client.uploadShare(id, byteArrayOf(1), false) },
            { client.resolveShareDownloadUrl(id) },
            { client.removeShare(id) },
            { client.listPlaceCatalogFiles() },
            { client.upload("$CLOUD_FEEDBACK_DIR/problem-1-abcd1234.json", byteArrayOf(1), "application/json") }
        ).forEach { operation ->
            val error = assertThrows(CloudUnavailableException::class.java) { operation() }
            assertEquals(CLOUD_PAUSED, error.message)
        }
        fail = false
        client.uploadShare(id, byteArrayOf(1), false)
    }

    @Test fun shareOperationsAndFontMetadataUseSessionAndConstrainedRelativePaths() {
        val calls = mutableListOf<String>()
        val client = CloudSubmissionClient { method, url, headers, body ->
            if (url.endsWith("/api/auth/login")) session
            else {
                assertEquals("test-session", headers["Authorization"])
                assertTrue(url.startsWith("$CLOUD_BASE/api/fs/"))
                val bytes = requireNotNull(body)
                if (method == "PUT") {
                    assertEquals(encodeCloudPath("$CLOUD_SHARE_DIR/$id.seb"), headers["File-Path"])
                    assertArrayEquals(byteArrayOf(1, 2), bytes)
                    calls += headers.getValue("Overwrite")
                } else {
                    val request = JSONObject(bytes.toString(Charsets.UTF_8))
                    if (url.endsWith("/remove")) {
                        assertEquals(CLOUD_SHARE_DIR, request.getString("dir"))
                        calls += request.getJSONArray("names").getString(0)
                    } else calls += request.getString("path")
                }
                CloudReply(200, """{"code":200,"data":{"raw_url":"https://storage.example.test/file"}}""")
            }
        }
        client.resolveFontDownloadUrl(fontPath)
        client.resolveShareDownloadUrl(id)
        client.uploadShare(id, byteArrayOf(1, 2), false)
        client.uploadShare(id, byteArrayOf(1, 2), true)
        client.removeShare(id)
        assertThrows(IllegalArgumentException::class.java) { client.removeShare("../other") }
        assertThrows(IllegalArgumentException::class.java) { client.resolveFontDownloadUrl("/eat record/fonts/../x.ttf") }
        assertEquals(listOf("/eat record/fonts/Yozai-Regular.ttf", "$CLOUD_SHARE_DIR/$id.seb",
            "false", "true", "$id.seb"), calls)
    }

    @Test fun wrongNameAndDuplicateShareRemainDistinctFromAnOutage() {
        val client = CloudSubmissionClient { method, url, _, _ ->
            when {
                url.endsWith("/api/auth/login") -> session
                method == "PUT" -> CloudReply(200, """{"code":500,"message":"object exists"}""")
                else -> CloudReply(200, """{"code":500,"message":"object not found"}""")
            }
        }
        assertTrue(assertThrows(IllegalStateException::class.java) {
            client.resolveShareDownloadUrl(id)
        }.message.orEmpty().contains("名称或密码"))
        assertTrue(assertThrows(IllegalStateException::class.java) {
            client.uploadShare(id, byteArrayOf(), false)
        }.message.orEmpty().contains("已经存在"))
    }

    @Test fun noDownloadFromUnsafeUrlsAndShareSizeStopsAtFirstExtraByte() {
        val client = CloudSubmissionClient { _, url, _, _ ->
            if (url.endsWith("/api/auth/login")) session
            else CloudReply(200, """{"code":200,"data":{"raw_url":"http://storage.example.test/file"}}""")
        }
        assertThrows(CloudUnavailableException::class.java) { client.resolveShareDownloadUrl(id) }
        assertThrows(IllegalArgumentException::class.java) { client.resolveFontDownloadUrl(fontPath) }
        val stream = ByteArrayInputStream(ByteArray(5_000_010))
        assertThrows(IllegalStateException::class.java) { SharedBillManager.readShareBytes(stream) }
        assertEquals(9, stream.available())
        val data = byteArrayOf(1, 2, 3)
        assertArrayEquals(data, SharedBillManager.readShareBytes(data.inputStream()))
    }

    @Test fun cancelledChecksAreNotPresentedAsAnOutage() {
        val client = CloudSubmissionClient { _, _, _, _ -> throw CancellationException() }
        assertThrows(CancellationException::class.java) {
            runBlocking { client.directoryAvailable(ProjectDirectory.SHARES) }
        }
    }
}

package icu.freefeng.singleentry.data

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class CloudSubmissionClientTest {
    private val success = CloudReply(200, """{"code":200}""")
    private val session = CloudReply(200, """{"code":200,"data":{"token":"test-session"}}""")
    private val name = "problem-1789604021413-f8b3f13b.json"

    @Test fun updatesUseTheSamePublicSessionAndAccountRelativeManifestAndApkPaths() {
        var logins = 0
        val metadataPaths = mutableListOf<String>()
        val client = CloudSubmissionClient { _, url, headers, body ->
            when {
                url.endsWith("/api/auth/login") -> {
                    logins++
                    val login = JSONObject(requireNotNull(body).toString(Charsets.UTF_8))
                    assertEquals("myapp", login.getString("username"))
                    assertEquals("", login.getString("password"))
                    session
                }
                url.endsWith("/api/fs/get") -> {
                    assertEquals("test-session", headers["Authorization"])
                    metadataPaths += JSONObject(requireNotNull(body).toString(Charsets.UTF_8)).getString("path")
                    CloudReply(200, """{"code":200,"data":{"raw_url":"https://storage.example.test/release.apk"}}""")
                }
                else -> {
                    assertTrue(headers.isEmpty())
                    assertTrue(url.startsWith("$CLOUD_BASE/p/lanzou/Myapp/single%20entry/version.json"))
                    CloudReply(200, """{"versionName":"1.3.11","versionCode":25}""")
                }
            }
        }
        assertEquals(25, client.readUpdateManifest().getInt("versionCode"))
        assertEquals("https://storage.example.test/release.apk",
            client.resolveReleaseDownloadUrl("/lanzou/Myapp/single entry/apk/single-entry-v1.3.11-build25.apk"))
        assertEquals(1, logins)
        assertEquals(listOf("/single entry/version.json", "/single entry/apk/single-entry-v1.3.11-build25.apk"), metadataPaths)
    }

    @Test fun updateDownloadsRejectPathsOutsideTheProjectAndUnsafeStorageUrls() {
        var calls = 0
        val client = CloudSubmissionClient { _, url, _, _ ->
            calls++
            if (url.endsWith("/api/auth/login")) session
            else CloudReply(200, """{"code":200,"data":{"raw_url":"http://storage.example.test/release.apk"}}""")
        }
        listOf("/another-app/x.apk", "/single entry/apk/../private.apk", "/single entry/apk/x.apk?token=x", "/single entry/apk/sub/x.apk").forEach {
            assertTrue(runCatching { client.resolveReleaseDownloadUrl(it) }.isFailure)
        }
        assertEquals(0, calls)
        assertTrue(runCatching { client.resolveReleaseDownloadUrl("/single entry/apk/release.apk") }.isFailure)
    }

    @Test fun publicSessionIsRuntimeOnlyAndUploadsUseAccountRelativePaths() {
        var logins = 0
        var uploads = 0
        val client = CloudSubmissionClient { method, url, headers, body ->
            if (url.endsWith("/api/auth/login")) {
                logins++
                assertEquals("POST", method)
                assertTrue(headers.isEmpty())
                val login = JSONObject(requireNotNull(body).toString(Charsets.UTF_8))
                assertEquals("myapp", login.getString("username"))
                assertEquals("", login.getString("password"))
                session
            } else {
                uploads++
                assertEquals("PUT", method)
                assertEquals("test-session", headers["Authorization"])
                assertEquals("false", headers["Overwrite"])
                assertEquals("false", headers["As-Task"])
                assertTrue(headers.getValue("File-Path").startsWith("/single%20entry/cloud/"))
                assertFalse(headers.getValue("File-Path").contains("/lanzou/Myapp"))
                success
            }
        }
        client.upload("$CLOUD_FEEDBACK_DIR/$name", byteArrayOf(1), "application/json")
        client.upload("$CLOUD_LOG_DIR/log.json", byteArrayOf(2), "application/json")
        assertEquals(1, logins)
        assertEquals(2, uploads)
    }

    @Test fun expiredSessionIsRenewedOnceButPermissionFailuresCannotLoop() {
        var logins = 0
        var puts = 0
        val client = CloudSubmissionClient { _, url, _, _ ->
            if (url.endsWith("/api/auth/login")) { logins++; session }
            else { puts++; if (puts == 1) CloudReply(200, """{"code":401}""") else success }
        }
        client.upload("$CLOUD_FEEDBACK_DIR/$name", byteArrayOf(), "application/json")
        assertEquals(2, logins)
        assertEquals(2, puts)
        var calls = 0
        val denied = CloudSubmissionClient { _, url, _, _ ->
            calls++
            if (url.endsWith("/api/auth/login")) session else CloudReply(200, """{"code":403,"message":"permission denied"}""")
        }
        assertTrue(runCatching { denied.upload("$CLOUD_FEEDBACK_DIR/$name", byteArrayOf(), "application/json") }.isFailure)
        assertEquals(4, calls)
    }

    @Test fun statusUsesProxyAndNeverForwardsTokenToDownloadService() {
        val client = CloudSubmissionClient { method, url, headers, body ->
            when {
                url.endsWith("/api/auth/login") -> session
                url.endsWith("/api/fs/get") -> {
                    assertEquals("test-session", headers["Authorization"])
                    assertEquals("$CLOUD_FEEDBACK_DIR/$name", JSONObject(requireNotNull(body).toString(Charsets.UTF_8)).getString("path"))
                    CloudReply(200, """{"code":200,"data":{"sign":"test-signature","raw_url":"https://storage.example.test/feedback"}}""")
                }
                else -> {
                    assertEquals("GET", method)
                    assertTrue(url.startsWith("$CLOUD_BASE/p/lanzou/Myapp/single%20entry/"))
                    assertTrue(headers.isEmpty())
                    assertNull(body)
                    CloudReply(200, """{"kind":"problem-feedback","status":"completed"}""")
                }
            }
        }
        assertEquals("completed", client.readProblem(name).getString("status"))
    }

    @Test fun failedProxyCanUseHttpsStorageWithoutCredentials() {
        var storageCalled = false
        val client = CloudSubmissionClient { _, url, headers, _ ->
            when {
                url.endsWith("/api/auth/login") -> session
                url.endsWith("/api/fs/get") -> CloudReply(200, """{"code":200,"data":{"raw_url":"https://storage.example.test/feedback"}}""")
                url.startsWith("$CLOUD_BASE/p/") -> CloudReply(403, "not allowed")
                else -> { storageCalled = true; assertTrue(headers.isEmpty()); CloudReply(200, """{"status":"pending"}""") }
            }
        }
        assertEquals("pending", client.readProblem(name).getString("status"))
        assertTrue(storageCalled)
    }

    @Test fun unusableSuccessfulProxyResponseTriesTheRawJsonWithoutCredentials() {
        listOf("<html>Checking your browser</html>", """{"code":500,"message":"not found","data":null}""").forEach { badProxy ->
            val downloadUrls = mutableListOf<String>()
            val client = CloudSubmissionClient { _, url, headers, _ ->
                when {
                    url.endsWith("/api/auth/login") -> session
                    url.endsWith("/api/fs/get") -> CloudReply(200, """{"code":200,"data":{"raw_url":"https://storage.example.test/feedback"}}""")
                    else -> {
                        downloadUrls += url
                        assertTrue(headers.isEmpty())
                        if (url.startsWith("$CLOUD_BASE/p/")) CloudReply(200, badProxy)
                        else CloudReply(200, "\uFEFF" + """{"status":"completed"}""")
                    }
                }
            }
            assertEquals("completed", client.readProblem(name).getString("status"))
            assertEquals(2, downloadUrls.size)
            assertEquals("https://storage.example.test/feedback", downloadUrls.last())
        }
    }

    @Test fun onlyProjectSubmissionPathsAndValidRecordNamesAreAccepted() {
        var calls = 0
        val client = CloudSubmissionClient { _, _, _, _ -> calls++; success }
        listOf("../private.json", "problem-1-12345678.json/../../x", "https://other.example.test/x").forEach {
            assertTrue(runCatching { client.readProblem(it) }.isFailure)
        }
        listOf("/other-app/x", "$CLOUD_FEEDBACK_DIR/../x", "$CLOUD_LOG_DIR/..\\x").forEach {
            assertTrue(runCatching { client.upload(it, byteArrayOf(), "application/json") }.isFailure)
        }
        assertEquals(0, calls)
    }
}

package icu.freefeng.singleentry.data

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DownloadableFontManagerTest {
    @get:Rule val folder = TemporaryFolder()
    private val font = DownloadableFontManager.fonts.single()
    private val address = "https://cdn.example.test/font.ttf"
    private val payload = ByteArray(2048) { 5 }

    private class Reply(
        url: URL,
        val status: Int = 200,
        val bytes: ByteArray = byteArrayOf(),
        val redirect: String? = null,
        val stream: InputStream = bytes.inputStream()
    ) : HttpURLConnection(url) {
        var closed = false
        override fun connect() = Unit
        override fun disconnect() { closed = true }
        override fun usingProxy() = false
        override fun getResponseCode() = status
        override fun getContentLengthLong() = bytes.size.toLong()
        override fun getInputStream() = stream
        override fun getHeaderField(name: String?) = if (name == "Location") redirect else null
    }

    private fun download(
        target: File,
        resolve: (String) -> String = { address },
        open: (URL) -> HttpURLConnection = { Reply(it, bytes = payload) }
    ) = runBlocking {
        DownloadableFontManager.downloadToFile(
            font, target, resolve, open, validate = { it.readBytes().contentEquals(payload) }
        )
    }

    @Test fun serverRecoveryResolvesAFreshUrlAndLocalCopiesRemainAvailableOffline() {
        val target = File(folder.root, font.fileName)
        var attempts = 0
        val resolve: (String) -> String = {
            assertEquals(font.openListPath, it)
            if (++attempts == 1) throw SocketTimeoutException()
            address
        }
        assertThrows(CloudUnavailableException::class.java) { download(target, resolve) }
        assertFalse(target.exists())
        assertArrayEquals(payload, download(target, resolve).readBytes())
        assertEquals(target, download(target, resolve))
        assertEquals(2, attempts)
    }

    @Test fun badRedirectsHttpFailuresAndInterruptedReadsLeaveNoPartialFont() {
        val target = File(folder.root, font.fileName)
        val url = URL(address)
        val timeout = object : InputStream() {
            override fun read(): Int = throw SocketTimeoutException()
        }
        val replies = listOf(
            Reply(url, 503), Reply(url, 302, redirect = "http://other.example.test/font"),
            Reply(url, bytes = payload, stream = timeout),
            Reply(url, bytes = payload, stream = byteArrayOf(1).inputStream()),
            Reply(url, bytes = "<html>offline</html>".toByteArray())
        )
        replies.forEach { reply ->
            assertThrows(CloudUnavailableException::class.java) { download(target) { reply } }
            assertTrue(reply.closed)
            assertTrue(folder.root.listFiles().orEmpty().isEmpty())
        }
    }

    @Test fun storageErrorsAndCancellationAreNotReportedAsServiceFailures() {
        val blocked = File(folder.newFile("blocked"), font.fileName)
        val storage = assertThrows(IOException::class.java) { download(blocked) }
        assertFalse(storage is CloudUnavailableException)
        val target = File(folder.root, font.fileName)
        assertThrows(CancellationException::class.java) {
            download(target, resolve = { throw CancellationException() })
        }
        assertFalse(target.exists())
    }
}

package icu.freefeng.singleentry.data

import android.content.Context
import android.graphics.Typeface
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

data class DownloadableFontSpec(
    val styleIndex: Int,
    val name: String,
    val fileName: String,
    internal val openListPath: String
)

/** Downloads optional fonts to app-private storage instead of packaging them in the APK. */
object DownloadableFontManager {
    val fonts: List<DownloadableFontSpec> = listOf(
        DownloadableFontSpec(
            styleIndex = 3,
            name = "悠哉手写",
            fileName = "Yozai-Regular.ttf",
            openListPath = "/lanzou/Myapp/eat record/fonts/Yozai-Regular.ttf"
        )
    )

    private const val CONNECT_TIMEOUT_MS = 5_000
    private const val READ_TIMEOUT_MS = 10_000
    private const val MAX_REDIRECTS = 4
    private const val MAX_FONT_BYTES = 32L * 1024L * 1024L
    private const val MIN_FONT_BYTES = 1_024L

    private data class CachedFont(
        val length: Long,
        val lastModified: Long,
        val family: FontFamily
    )

    private val familyCache = ConcurrentHashMap<Int, CachedFont>()

    fun spec(styleIndex: Int): DownloadableFontSpec? =
        fonts.firstOrNull { it.styleIndex == styleIndex }

    fun fontFile(context: Context, styleIndex: Int): File? = spec(styleIndex)?.let { font ->
        File(File(context.noBackupFilesDir, "fonts"), font.fileName)
    }

    fun isDownloaded(context: Context, styleIndex: Int): Boolean =
        fontFile(context, styleIndex)?.let(::isValidFontFile) == true

    /** Returns null when the optional font is absent or fails validation. */
    fun fontFamily(context: Context, styleIndex: Int): FontFamily? {
        val file = fontFile(context, styleIndex) ?: return null
        val cached = familyCache[styleIndex]
        if (
            cached != null &&
            cached.length == file.length() &&
            cached.lastModified == file.lastModified()
        ) {
            return cached.family
        }
        if (!isValidFontFile(file)) {
            familyCache.remove(styleIndex)
            return null
        }
        return runCatching { FontFamily(Font(file)) }
            .getOrNull()
            ?.also { family ->
                familyCache[styleIndex] = CachedFont(
                    length = file.length(),
                    lastModified = file.lastModified(),
                    family = family
                )
            }
    }

    /**
     * Resolves a fresh OpenList raw URL, downloads to a temporary file, validates it as a
     * Typeface and only then replaces the installed copy. [onProgress] runs on the main thread.
     */
    suspend fun download(
        context: Context,
        styleIndex: Int,
        onProgress: (Int) -> Unit = {}
    ): File = withContext(Dispatchers.IO) {
        val font = spec(styleIndex) ?: throw IllegalArgumentException("未知字体样式：$styleIndex")
        val target = fontFile(context, styleIndex)
            ?: throw IllegalArgumentException("未知字体样式：$styleIndex")
        downloadToFile(font, target) { progress ->
            withContext(Dispatchers.Main.immediate) { onProgress(progress) }
        }
    }

    internal suspend fun downloadToFile(
        font: DownloadableFontSpec,
        target: File,
        resolveUrl: (String) -> String = { CloudSubmissionClient().resolveFontDownloadUrl(it) },
        openConnection: (URL) -> HttpURLConnection = { it.openConnection() as HttpURLConnection },
        validate: (File) -> Boolean = ::isValidFontFile,
        report: suspend (Int) -> Unit = {}
    ): File {
        if (target.isFile && validate(target)) return target
        val directory = target.parentFile ?: throw IOException("无法创建字体目录")
        if (!directory.exists() && !directory.mkdirs()) throw IOException("无法创建字体目录")
        val temporary = File(directory, ".${font.fileName}.${System.nanoTime()}.part")

        report(0)
        try {
            val rawUrl = remote { resolveUrl(font.openListPath) }
            val connection = remote { openFollowingRedirects(rawUrl, openConnection) }
            try {
                val expectedLength = remote { connection.contentLengthLong }
                if (expectedLength > MAX_FONT_BYTES) throw CloudUnavailableException()
                remote { connection.inputStream }.use { input ->
                    temporary.outputStream().buffered().use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        var copied = 0L
                        var lastProgress = 0
                        while (true) {
                            val count = remote { input.read(buffer) }
                            if (count < 0) break
                            copied += count
                            if (copied > MAX_FONT_BYTES) throw CloudUnavailableException()
                            output.write(buffer, 0, count)
                            if (expectedLength > 0L) {
                                val progress = ((copied * 100L) / expectedLength)
                                    .toInt()
                                    .coerceIn(0, 99)
                                if (progress != lastProgress) {
                                    lastProgress = progress
                                    report(progress)
                                }
                            }
                        }
                        if (expectedLength >= 0 && copied != expectedLength) throw CloudUnavailableException()
                    }
                }
            } finally {
                connection.disconnect()
            }

            if (!validate(temporary)) throw CloudUnavailableException()
            currentCoroutineContext().ensureActive()
            replaceAtomically(temporary, target)
            familyCache.remove(font.styleIndex)
            report(100)
            return target
        } finally {
            temporary.delete()
        }
    }

    // Only wrap the server/CDN operations. Local write errors must remain distinguishable.
    private suspend inline fun <T> remote(block: () -> T): T {
        currentCoroutineContext().ensureActive()
        return try {
            block()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (unavailable: CloudUnavailableException) {
            throw unavailable
        } catch (error: Exception) {
            currentCoroutineContext().ensureActive()
            throw CloudUnavailableException(error)
        }
    }

    private fun isValidFontFile(file: File): Boolean {
        if (!file.isFile || file.length() !in MIN_FONT_BYTES..MAX_FONT_BYTES) return false
        return runCatching { Typeface.createFromFile(file) }.isSuccess
    }

    private fun openFollowingRedirects(address: String, openConnection: (URL) -> HttpURLConnection): HttpURLConnection {
        var current = URL(address)
        repeat(MAX_REDIRECTS + 1) { redirectCount ->
            if (current.protocol != "https" || current.host.isBlank() || current.userInfo != null) {
                throw IOException("字体下载地址不可用")
            }
            val connection = openConnection(current).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty("Accept", "font/ttf,application/octet-stream,*/*")
                setRequestProperty("User-Agent", "single-entry-android")
            }
            var accepted = false
            try {
                val code = connection.responseCode
                if (code == HttpURLConnection.HTTP_OK) {
                    accepted = true
                    return connection
                }
                if (code !in setOf(301, 302, 303, 307, 308)) throw IOException("字体下载失败（HTTP $code）")
                val location = connection.getHeaderField("Location")
                if (location.isNullOrBlank()) throw IOException("字体下载重定向缺少地址")
                if (redirectCount >= MAX_REDIRECTS) throw IOException("字体下载重定向次数过多")
                current = URL(current, location)
            } finally {
                if (!accepted) connection.disconnect()
            }
        }
        throw IOException("字体下载重定向次数过多")
    }

    private fun replaceAtomically(source: File, target: File) {
        try {
            Files.move(
                source.toPath(),
                target.toPath(),
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING
            )
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(source.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }
}

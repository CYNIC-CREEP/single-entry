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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class DownloadableFontSpec(
    val styleIndex: Int,
    val name: String,
    val url: String,
    val fileName: String,
    internal val openListPath: String
)

/** Downloads optional fonts to app-private storage instead of packaging them in the APK. */
object DownloadableFontManager {
    val fonts: List<DownloadableFontSpec> = listOf(
        DownloadableFontSpec(
            styleIndex = 2,
            name = "小赖手写",
            url = "https://pan.freefeng.icu/lanzou/Myapp/eat%20record/fonts/Xiaolai-Regular.ttf",
            fileName = "Xiaolai-Regular.ttf",
            openListPath = "/lanzou/Myapp/eat record/fonts/Xiaolai-Regular.ttf"
        ),
        DownloadableFontSpec(
            styleIndex = 3,
            name = "悠哉手写",
            url = "https://pan.freefeng.icu/lanzou/Myapp/eat%20record/fonts/Yozai-Regular.ttf",
            fileName = "Yozai-Regular.ttf",
            openListPath = "/lanzou/Myapp/eat record/fonts/Yozai-Regular.ttf"
        )
    )

    private const val OPENLIST_FILE_API = "https://pan.freefeng.icu/api/fs/get"
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 30_000
    private const val MAX_REDIRECTS = 6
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
        val directory = target.parentFile ?: throw IOException("无法创建字体目录")
        if (!directory.exists() && !directory.mkdirs()) throw IOException("无法创建字体目录")
        val temporary = File(directory, ".${font.fileName}.${System.nanoTime()}.part")

        suspend fun report(progress: Int) {
            withContext(Dispatchers.Main.immediate) {
                onProgress(progress.coerceIn(0, 100))
            }
        }

        report(0)
        try {
            val rawUrl = resolveRawUrl(font.openListPath)
            val connection = openFollowingRedirects(rawUrl)
            try {
                val expectedLength = connection.contentLengthLong
                if (expectedLength > MAX_FONT_BYTES) throw IOException("字体文件过大")
                connection.inputStream.use { input ->
                    temporary.outputStream().buffered().use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        var copied = 0L
                        var lastProgress = -1
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            copied += count
                            if (copied > MAX_FONT_BYTES) throw IOException("字体文件过大")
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
                    }
                }
            } finally {
                connection.disconnect()
            }

            if (!isValidFontFile(temporary)) throw IOException("下载的文件不是有效字体")
            replaceAtomically(temporary, target)
            familyCache.remove(styleIndex)
            report(100)
            target
        } catch (error: Throwable) {
            temporary.delete()
            throw error
        }
    }

    private fun resolveRawUrl(path: String): String {
        val connection = (URL(OPENLIST_FILE_API).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "single-entry-android")
        }
        return try {
            val request = JSONObject()
                .put("path", path)
                .put("password", "")
                .toString()
                .toByteArray(Charsets.UTF_8)
            connection.setFixedLengthStreamingMode(request.size)
            connection.outputStream.use { it.write(request) }
            val code = connection.responseCode
            if (code !in 200..299) throw IOException("字体地址解析失败（HTTP $code）")
            val response = connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                val text = reader.readText()
                if (text.length > 1_000_000) throw IOException("字体地址响应异常")
                JSONObject(text)
            }
            if (response.optInt("code", 200) != 200) {
                throw IOException(response.optString("message", "字体地址解析失败"))
            }
            response.optJSONObject("data")
                ?.optString("raw_url")
                ?.takeIf { it.isNotBlank() }
                ?: throw IOException("字体地址解析失败")
        } finally {
            connection.disconnect()
        }
    }

    private fun isValidFontFile(file: File): Boolean {
        if (!file.isFile || file.length() !in MIN_FONT_BYTES..MAX_FONT_BYTES) return false
        return runCatching { Typeface.createFromFile(file) }.isSuccess
    }

    private fun openFollowingRedirects(address: String): HttpURLConnection {
        var current = URL(address)
        repeat(MAX_REDIRECTS + 1) { redirectCount ->
            if (current.protocol != "https") throw IOException("字体下载地址必须使用 HTTPS")
            val connection = (current.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty("Accept", "font/ttf,application/octet-stream,*/*")
                setRequestProperty("User-Agent", "single-entry-android")
            }
            val code = connection.responseCode
            if (code in 200..299) return connection
            if (code in setOf(301, 302, 303, 307, 308)) {
                val location = connection.getHeaderField("Location")
                connection.disconnect()
                if (location.isNullOrBlank()) throw IOException("字体下载重定向缺少地址")
                if (redirectCount >= MAX_REDIRECTS) throw IOException("字体下载重定向次数过多")
                current = URL(current, location)
            } else {
                connection.disconnect()
                throw IOException("字体下载失败（HTTP $code）")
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

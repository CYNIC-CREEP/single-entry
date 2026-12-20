package icu.freefeng.singleentry.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.file.Files
import java.nio.file.LinkOption
import java.security.DigestOutputStream
import java.security.MessageDigest
import java.util.Base64
import java.util.UUID
import java.util.concurrent.CancellationException

internal fun exportedFileName(path: String, mime: String): String {
    val extension = BillExportFormat.entries.first { it.mimeType == mime }.extension
    val name = path.substringAfterLast('/').substringAfterLast('\\').trim()
    return name.takeIf {
        it.endsWith(".$extension", ignoreCase = true) && !it.startsWith('.') &&
            it.none(Char::isISOControl) && it.toByteArray().size <= 255
    } ?: "账单.$extension"
}

private const val EXPORT_CACHE = "export_copies"
private const val COPY_LIFETIME = 24 * 60 * 60 * 1000L
private val sessionName = Regex("""[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}""")

private fun discardFile(file: File) {
    if (!file.delete() && file.setWritable(true, true) && !file.delete()) file.setReadOnly()
}

internal fun pruneBillCopies(cacheDir: File, now: Long = System.currentTimeMillis()) {
    val root = File(cacheDir, EXPORT_CACHE)
    if (!Files.isDirectory(root.toPath(), LinkOption.NOFOLLOW_LINKS)) return
    root.listFiles()?.forEach { dir ->
        if (!sessionName.matches(dir.name) || !Files.isDirectory(dir.toPath(), LinkOption.NOFOLLOW_LINKS)) return@forEach
        if (dir.lastModified() !in 1L..(now - COPY_LIFETIME)) return@forEach
        for (file in dir.listFiles().orEmpty()) {
            if (Files.isRegularFile(file.toPath(), LinkOption.NOFOLLOW_LINKS)) discardFile(file)
        }
        dir.delete()
    }
}

internal class StagedBill(val file: File, val byteCount: Long, val sha256: String) {
    fun discard() {
        discardFile(file)
        file.parentFile?.delete()
    }

    fun publishTo(output: OutputStream) {
        file.inputStream().use { transferBill(it, output, byteCount, sha256) }
        output.flush()
    }
}

/** Generate once in a unique directory. Do not expose a URI for a partial or empty file. */
internal fun stageBill(
    cacheDir: File,
    name: String,
    expectedSize: Long = -1L,
    expectedDigest: String? = null,
    writer: (OutputStream) -> Unit
): StagedBill {
    require(name.isNotBlank() && name != "." && name != ".." && '/' !in name && '\\' !in name)
    val root = File(cacheDir, EXPORT_CACHE)
    if (!root.mkdirs() && !Files.isDirectory(root.toPath(), LinkOption.NOFOLLOW_LINKS)) throw IOException()
    val directory = File(root, UUID.randomUUID().toString())
    if (!directory.mkdir()) throw IOException()
    val file = File(directory, name)
    var ready = false
    try {
        val digest = MessageDigest.getInstance("SHA-256")
        DigestOutputStream(file.outputStream(), digest).buffered().use(writer)
        val size = file.length()
        val hash = Base64.getEncoder().encodeToString(digest.digest())
        if (size == 0L || expectedSize >= 0 && size != expectedSize ||
            expectedDigest != null && expectedDigest != hash || !file.setReadOnly()) throw IOException()
        ready = true
        return StagedBill(file, size, hash)
    } finally {
        if (!ready) {
            discardFile(file)
            directory.delete()
        }
    }
}

/** Verify bytes even if a provider recycled an id or another export used the same display name. */
internal fun transferBill(
    input: InputStream,
    output: OutputStream?,
    expectedSize: Long,
    expectedDigest: String?,
    checkActive: () -> Unit = {}
) {
    var size = 0L
    val digest = expectedDigest?.let { MessageDigest.getInstance("SHA-256") }
    val buffer = ByteArray(64 * 1024)
    while (true) {
        checkActive()
        val count = input.read(buffer)
        if (count < 0) break
        size += count
        if (expectedSize >= 0 && size > expectedSize) throw IOException()
        digest?.update(buffer, 0, count)
        output?.write(buffer, 0, count)
    }
    if (size == 0L || expectedSize >= 0 && size != expectedSize) throw IOException()
    if (digest != null && Base64.getEncoder().encodeToString(digest.digest()) != expectedDigest) throw IOException()
}

internal fun copyExportForReader(
    cacheDir: File, name: String, input: InputStream, expectedSize: Long,
    expectedDigest: String? = null, checkActive: () -> Unit = {}
): File = stageBill(cacheDir, name, expectedSize, expectedDigest) { output ->
    transferBill(input, output, expectedSize, null, checkActive)
}.file

private fun Context.verifyReader(uri: Uri, size: Long, hash: String?, checkActive: () -> Unit = {}) {
    val input = contentResolver.openInputStream(uri) ?: throw FileNotFoundException()
    input.use { transferBill(it, null, size, hash, checkActive) }
}

internal fun Context.verifiedBillUri(staged: StagedBill): Uri {
    val uri = FileProvider.getUriForFile(this, "$packageName.files", staged.file)
    verifyReader(uri, staged.byteCount, staged.sha256)
    return uri
}

/** Consult Downloads lazily and only if the existing reader could not be verified. */
internal fun <T : Any> verifiedBillReader(cached: T?, verify: (T) -> Unit, restore: () -> T): T {
    if (cached != null) {
        try {
            verify(cached)
            return cached
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: IOException) {
            // The OS may reclaim cache storage while the result dialog is open.
        } catch (_: SecurityException) {
            // Recreate the grant from a verified private copy.
        }
    }
    return restore().also(verify)
}

/** Never forward the public URI or replace a good copy when no viewer is installed. */
internal fun Context.readerForBill(document: ExportedDocument, checkActive: () -> Unit): Uri {
    var recovered: File? = null
    try {
        val uri = verifiedBillReader(document.readerUri, verify = {
            verifyReader(it, document.byteCount, document.sha256, checkActive)
        }) {
            checkActive()
            val name = exportedFileName(document.displayPath, document.mimeType)
            val source = contentResolver.openInputStream(document.uri) ?: throw FileNotFoundException()
            val file = source.use {
                copyExportForReader(cacheDir, name, it, document.byteCount, document.sha256, checkActive).also { recovered = it }
            }
            checkActive()
            FileProvider.getUriForFile(this, "$packageName.files", file)
        }
        document.readerUri = uri
        recovered = null
        return uri
    } finally {
        recovered?.let {
            discardFile(it)
            it.parentFile?.delete()
        }
    }
}

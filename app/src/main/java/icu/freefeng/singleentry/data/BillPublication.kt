package icu.freefeng.singleentry.data

import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream

internal open class BillPublicationFailure(message: String) : IOException(message)
internal class BillNameConflict : BillPublicationFailure(
    "下载目录已有同名账单，无法确认归属或安全替换。请先移走或重命名原文件。"
)
private class RollbackFailed : BillPublicationFailure(
    "未能恢复原文件，旧账单的保护副本已留在应用内。请先核对下载目录，不要卸载应用。"
)

private const val DIRECTORY = "Download/single entry/"

/** Serialize lookup and publication. Previously granted private copies remain immutable. */
@Synchronized
internal fun publishBill(context: Context, staged: StagedBill, reader: Uri, format: BillExportFormat): ExportedDocument {
    val name = staged.file.name
    val location = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        DIRECTORY + name to MediaBillPublication(context).publish(staged, format.mimeType)
    } else {
        @Suppress("DEPRECATION")
        val directory = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "single entry")
        val receipts = File(context.noBackupFilesDir, "legacy-bill-receipts")
        val file = publishLegacyBill(directory, receipts, staged)
        file.absolutePath to FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    }
    return ExportedDocument(location.first, location.second, format.mimeType, reader, staged.byteCount, staged.sha256)
}

internal data class BillDownloadRow(
    val id: Long, val path: String?, val name: String?, val owner: String?, val pending: Boolean
) {
    fun ownedBy(app: String, expectedName: String) = id > 0 && owner == app && name == expectedName &&
        path?.trimEnd('/') == DIRECTORY.trimEnd('/') && !pending
}

/** Opening "rw" preserves the file. Read the same descriptor before, after, and on rollback. */
internal fun replaceBillBytes(
    original: StagedBill, replacement: StagedBill, output: FileOutputStream, read: () -> InputStream
) {
    fun verify(bill: StagedBill) {
        output.channel.position(0)
        read().use { transferBill(it, null, bill.byteCount, bill.sha256) }
    }
    fun overwrite(bill: StagedBill) {
        output.channel.position(0)
        bill.publishTo(output)
        output.channel.truncate(bill.byteCount)
        output.fd.sync()
        verify(bill)
    }
    try {
        // Reject non-seekable providers, stale downloads and damaged rollback data before writing.
        original.file.inputStream().use { transferBill(it, null, original.byteCount, original.sha256) }
        output.fd.sync()
        verify(original)
    } catch (_: Exception) {
        throw BillNameConflict()
    }
    if (original.sha256 == replacement.sha256) return
    try {
        overwrite(replacement)
    } catch (_: Exception) {
        try {
            overwrite(original)
        } catch (_: Exception) {
            throw RollbackFailed()
        }
        throw BillPublicationFailure("替换未完成，已恢复原账单。请检查剩余空间后重试。")
    }
}

@android.annotation.TargetApi(Build.VERSION_CODES.Q)
private class MediaBillPublication(private val context: Context) {
    private val resolver: ContentResolver = context.contentResolver
    private val downloads = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    private val fields = arrayOf(
        MediaStore.Downloads._ID, MediaStore.Downloads.RELATIVE_PATH, MediaStore.Downloads.DISPLAY_NAME,
        MediaStore.Downloads.OWNER_PACKAGE_NAME, MediaStore.Downloads.IS_PENDING
    )

    private fun existing(name: String): BillDownloadRow? {
        val selection = "${fields[2]}=? AND ${fields[1]} IN (?,?)"
        val args = arrayOf(name, DIRECTORY, DIRECTORY.trimEnd('/'))
        val cursor = resolver.query(downloads, fields, selection, args, null) ?: throw BillNameConflict()
        cursor.use {
            if (!it.moveToFirst()) return null
            val row = BillDownloadRow(it.getLong(0), it.getString(1), it.getString(2), it.getString(3), it.getInt(4) != 0)
            if (it.moveToNext() || !row.ownedBy(context.packageName, name)) throw BillNameConflict()
            return row
        }
    }

    fun publish(staged: StagedBill, mime: String): Uri {
        val name = staged.file.name
        val previous = existing(name) ?: return create(staged, mime)
        val uri = ContentUris.withAppendedId(downloads, previous.id)
        // An interrupted write must not allow the next export to overwrite the recovery copy.
        val recovery = File(context.noBackupFilesDir, "bill-rollback/${previous.id}")
        if (File(recovery, "export_copies").listFiles()?.isNotEmpty() == true) throw RollbackFailed()
        val original = try {
            stageBill(recovery, name) { out ->
                val source = resolver.openInputStream(uri) ?: throw IOException()
                source.use { it.copyTo(out) }
            }
        } catch (_: Exception) {
            throw BillNameConflict()
        }
        var preserve = false
        try {
            if (existing(name) != previous) throw BillNameConflict()
            val fd = resolver.openFileDescriptor(uri, "rw") ?: throw BillNameConflict()
            ParcelFileDescriptor.AutoCloseOutputStream(fd).use { output ->
                if (existing(name) != previous) throw BillNameConflict()
                replaceBillBytes(original, staged, output) {
                    ParcelFileDescriptor.AutoCloseInputStream(ParcelFileDescriptor.dup(fd.fileDescriptor))
                }
            }
        } catch (failure: RollbackFailed) {
            preserve = true
            throw failure
        } finally {
            if (!preserve) original.discard()
        }
        return uri
    }

    private fun create(staged: StagedBill, mime: String): Uri {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, staged.file.name)
            put(MediaStore.Downloads.MIME_TYPE, mime)
            put(MediaStore.Downloads.RELATIVE_PATH, DIRECTORY)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val inserted = resolver.insert(downloads, values) ?: throw IOException()
        try {
            val fd = resolver.openFileDescriptor(inserted, "w") ?: throw IOException()
            ParcelFileDescriptor.AutoCloseOutputStream(fd).use { output ->
                staged.publishTo(output)
                val bytes = fd.statSize
                if (bytes >= 0 && bytes != staged.byteCount) throw IOException()
            }
            val ready = ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
            if (resolver.update(inserted, ready, null, null) != 1) throw IOException()
            // A conflicting file owned by another app may have been invisible during lookup.
            // Never accept a provider-generated numbered suffix or delete by filename.
            if (existing(staged.file.name)?.id != ContentUris.parseId(inserted)) throw BillNameConflict()
            return inserted
        } catch (error: Throwable) {
            runCatching { resolver.delete(inserted, null, null) }
            throw error
        }
    }
}

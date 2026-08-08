package icu.freefeng.singleentry.data

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File

object TextBillManager {
    fun writeMonth(context: Context, entries: List<LedgerEntry>, month: String): ExportedDocument {
        val content = MarkdownBillManager.buildMonthContent(entries, month)
            .replace("**", "")
            .replace(Regex("(?m)^> "), "备注：")
        return writeText(context, fileName(month), content)
    }

    internal fun fileName(month: String): String {
        val values = month.split('-')
        return if (values.size == 2) {
            "${values[0]}年${values[1].toIntOrNull() ?: values[1]}月账单.txt"
        } else "$month 账单.txt"
    }

    private fun writeText(context: Context, fileName: String, content: String): ExportedDocument {
        val bytes = content.toByteArray(Charsets.UTF_8)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/single entry")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("无法在 Download 中创建 TXT")
            try {
                resolver.openOutputStream(uri, "w")?.use { it.write(bytes) } ?: error("无法写入 TXT")
                resolver.update(uri, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
            } catch (error: Throwable) {
                resolver.delete(uri, null, null)
                throw error
            }
            ExportedDocument("Download/single entry/$fileName", uri, "text/plain")
        } else {
            @Suppress("DEPRECATION")
            val directory = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "single entry")
            if (!directory.exists() && !directory.mkdirs()) error("无法创建 Download/single entry")
            val file = File(directory, fileName).apply { writeText(content, Charsets.UTF_8) }
            ExportedDocument(
                file.absolutePath,
                FileProvider.getUriForFile(context, "${context.packageName}.files", file),
                "text/plain"
            )
        }
    }
}

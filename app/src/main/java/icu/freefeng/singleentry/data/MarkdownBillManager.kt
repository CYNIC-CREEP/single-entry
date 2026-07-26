package icu.freefeng.singleentry.data

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import icu.freefeng.singleentry.ui.formatSignedMoney

object MarkdownBillManager {
    fun writeMonth(context: Context, entries: List<LedgerEntry>, month: String): ExportedDocument {
        val content = buildMonthContent(entries, month)
        return writeText(context, fileName(month), content)
    }

    internal fun fileName(month: String): String {
        val values = month.split('-')
        return if (values.size == 2) {
            "${values[0]}年${values[1].toIntOrNull() ?: values[1]}月账单.md"
        } else "$month 账单.md"
    }

    internal fun buildMonthContent(entries: List<LedgerEntry>, month: String): String {
        val monthEntries = entries.filter {
            SimpleDateFormat("yyyy-MM", Locale.US).format(Date(it.timestamp)) == month
        }.sortedBy { it.timestamp }
        val dayGroups = monthEntries
            .groupBy { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(it.timestamp)) }
            .toSortedMap()
            .filterValues { day -> day.any { it.type == EntryType.INCOME || it.type == EntryType.EXPENSE } }
        if (dayGroups.isEmpty()) error("这个月没有可以导出的收支账目")
        return buildString {
            dayGroups.forEach { (_, dayEntries) ->
                    val date = Date(dayEntries.first().timestamp)
                    append("**")
                    append(SimpleDateFormat("M月d日", Locale.CHINA).format(date))
                    append(" (")
                    append(SimpleDateFormat("EEE", Locale.CHINA).format(date))
                    appendLine(")**")
                    appendLine()
                    val incomes = dayEntries.filter { it.type == EntryType.INCOME }
                    val income = incomes.sumOf { it.amountCents }
                    if (incomes.isNotEmpty()) {
                        append("**收入：")
                        append(formatSignedMoney(income))
                        append(" (")
                        append(incomes.joinToString("/") { "${it.title} ${money(it.amountCents)}" })
                        append(')')
                        appendLine("**")
                        appendLine()
                    }
                    val expenses = dayEntries.filter { it.type == EntryType.EXPENSE }
                    if (expenses.isNotEmpty()) {
                        appendLine("**支出：**")
                        appendLine()
                        expenses.forEach {
                            appendLine("- ${it.title} ${money(it.amountCents)}")
                            appendLine()
                        }
                    }
                    val expense = expenses.sumOf { it.amountCents }
                    val balance = income - expense
                    appendLine("  **当日合计：${formatSignedMoney(balance)}**")
                    appendLine()
                    dayEntries.firstOrNull { it.type == EntryType.NOTE }?.let {
                        appendLine("> ${it.title.replace("\n", "  \n> ")}")
                        appendLine()
                    }
                }
        }
    }

    private fun money(cents: Long) = String.format(Locale.US, "%.2f", cents / 100.0)

    private fun writeText(context: Context, fileName: String, content: String): ExportedDocument {
        val bytes = content.toByteArray(Charsets.UTF_8)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "text/markdown")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/single entry")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("无法在 Download 中创建 Markdown")
            try {
                resolver.openOutputStream(uri, "w")?.use { it.write(bytes) } ?: error("无法写入 Markdown")
                resolver.update(uri, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
            } catch (error: Throwable) {
                resolver.delete(uri, null, null)
                throw error
            }
            ExportedDocument("Download/single entry/$fileName", uri, "text/markdown")
        } else {
            @Suppress("DEPRECATION")
            val directory = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "single entry")
            if (!directory.exists() && !directory.mkdirs()) error("无法创建 Download/single entry")
            val file = File(directory, fileName).apply { writeText(content, Charsets.UTF_8) }
            ExportedDocument(
                file.absolutePath,
                FileProvider.getUriForFile(context, "${context.packageName}.files", file),
                "text/markdown"
            )
        }
    }
}

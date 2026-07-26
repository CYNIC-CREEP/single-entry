package icu.freefeng.singleentry.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import icu.freefeng.singleentry.ui.formatSignedMoney
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportGenerator {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 42f
    private val navy = Color.rgb(31, 48, 71)
    private val warm = Color.rgb(250, 247, 240)
    private val ink = Color.rgb(43, 47, 52)
    private val muted = Color.rgb(106, 111, 118)
    private val line = Color.rgb(224, 218, 207)
    private val green = Color.rgb(50, 137, 98)
    private val red = Color.rgb(193, 76, 67)
    private val blue = Color.rgb(57, 104, 164)

    fun writeReport(
        context: Context,
        entries: List<LedgerEntry>,
        preferences: AppPreferences,
        month: String
    ): ExportedDocument {
        val monthEntries = entries.filter { monthKey(it.timestamp) == month }.sortedBy { it.timestamp }
        if (monthEntries.isEmpty()) error("这个月没有可以导出的账目")
        val document = PdfDocument()
        try {
            var pageNumber = 1
            var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas = page.canvas
            drawPageBackground(canvas)
            var y = drawCover(canvas, month, monthEntries, preferences)
            y = drawTableHeader(canvas, y)
            monthEntries.forEach { entry ->
                if (y + 42f > PAGE_HEIGHT - 42f) {
                    drawFooter(canvas, pageNumber)
                    document.finishPage(page)
                    pageNumber++
                    page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    drawPageBackground(canvas)
                    text(canvas, "${monthLabel(month)} · 账单明细", MARGIN, 52f, 18f, navy, bold = true)
                    y = drawTableHeader(canvas, 76f)
                }
                y = drawEntryRow(canvas, entry, y)
            }
            drawFooter(canvas, pageNumber)
            document.finishPage(page)
            val name = "single-entry-$month-财务报告.pdf"
            return writeToDownloads(context, name) { output -> document.writeTo(output) }
        } finally {
            document.close()
        }
    }

    private fun drawCover(
        canvas: Canvas,
        month: String,
        entries: List<LedgerEntry>,
        preferences: AppPreferences
    ): Float {
        val expense = entries.filter { it.type == EntryType.EXPENSE }.sumOf { it.amountCents }
        val income = entries.filter { it.type == EntryType.INCOME }.sumOf { it.amountCents }
        val balance = income - expense
        text(canvas, "single entry", MARGIN, 46f, 12f, muted, letterSpacing = 0.12f)
        text(canvas, "${monthLabel(month)} 财务报告", MARGIN, 79f, 28f, navy, bold = true)
        text(canvas, "把每一笔认真生活，都收进这本小账本。", MARGIN, 102f, 10f, muted)

        roundRect(canvas, MARGIN, 122f, PAGE_WIDTH - MARGIN, 210f, 14f, Color.WHITE)
        summaryFigure(canvas, "收入", income, MARGIN + 22f, 151f, green)
        summaryFigure(canvas, "支出", expense, MARGIN + 186f, 151f, red)
        summaryFigure(canvas, "结余", balance, MARGIN + 350f, 151f, blue, signed = true)

        val budgetCents = (preferences.budgetForMonth(month).expenseBudget * 100).toLong()
        val insight = when {
            budgetCents > 0 && expense > budgetCents -> "本月消费超出预算 ${money(expense - budgetCents)} 元。下个月可以先照顾最重要的支出。"
            budgetCents > 0 && expense < budgetCents * 6 / 10 -> "本月消费低于预算很多，克制得刚刚好，继续保持。"
            income > expense -> "本月收入覆盖支出，留下了 ${money(balance)} 元结余，值得表扬。"
            else -> "账目记录得很完整，清楚看见钱去了哪里，就是很好的开始。"
        }
        roundRect(canvas, MARGIN, 226f, PAGE_WIDTH - MARGIN, 280f, 12f, Color.rgb(238, 241, 245))
        text(canvas, "本月观察", MARGIN + 16f, 248f, 11f, navy, bold = true)
        drawWrappedText(canvas, insight, MARGIN + 92f, 247f, PAGE_WIDTH - MARGIN - 16f, 9.5f, muted, 15f)

        val categories = entries.filter { it.type == EntryType.EXPENSE }
            .groupBy { it.category }.mapValues { (_, list) -> list.sumOf { it.amountCents } }
            .toList().sortedByDescending { it.second }.take(4)
        var categoryY = 300f
        if (categories.isNotEmpty()) {
            text(canvas, "支出去向", MARGIN, categoryY, 12f, navy, bold = true)
            categoryY += 12f
            val maximum = categories.maxOf { it.second }.coerceAtLeast(1)
            categories.forEach { (category, cents) ->
                categoryY += 18f
                text(canvas, categoryOf(category).label, MARGIN, categoryY, 9f, ink)
                roundRect(canvas, MARGIN + 65f, categoryY - 8f, PAGE_WIDTH - MARGIN - 88f, categoryY, 4f, Color.rgb(233, 228, 219))
                val barRight = MARGIN + 65f + (PAGE_WIDTH - MARGIN * 2 - 153f) * cents / maximum.toFloat()
                roundRect(canvas, MARGIN + 65f, categoryY - 8f, barRight, categoryY, 4f, navy)
                text(canvas, "¥${money(cents)}", PAGE_WIDTH - MARGIN, categoryY, 8.5f, muted, alignRight = true)
            }
        }
        return categoryY + 28f
    }

    private fun drawTableHeader(canvas: Canvas, top: Float): Float {
        roundRect(canvas, MARGIN, top, PAGE_WIDTH - MARGIN, top + 28f, 7f, navy)
        text(canvas, "日期", MARGIN + 12f, top + 18f, 9f, Color.WHITE, bold = true)
        text(canvas, "明细账单", MARGIN + 82f, top + 18f, 9f, Color.WHITE, bold = true)
        text(canvas, "标记", MARGIN + 340f, top + 18f, 9f, Color.WHITE, bold = true)
        text(canvas, "金额", PAGE_WIDTH - MARGIN - 12f, top + 18f, 9f, Color.WHITE, bold = true, alignRight = true)
        return top + 28f
    }

    private fun drawEntryRow(canvas: Canvas, entry: LedgerEntry, top: Float): Float {
        val bottom = top + 38f
        canvas.drawLine(MARGIN, bottom, PAGE_WIDTH - MARGIN, bottom, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = line; strokeWidth = 0.8f })
        text(canvas, SimpleDateFormat("M月d日", Locale.CHINA).format(Date(entry.timestamp)), MARGIN + 12f, top + 16f, 8.7f, ink)
        if (entry.type == EntryType.NOTE) {
            text(canvas, "今日备注", MARGIN + 82f, top + 15f, 9.3f, navy, bold = true)
            text(canvas, entry.title.replace('\n', ' ').take(52), MARGIN + 82f, top + 29f, 7.5f, muted)
            text(canvas, "说明", MARGIN + 340f, top + 21f, 8.5f, muted)
            return bottom
        }
        text(canvas, entry.title.take(24), MARGIN + 82f, top + 15f, 9.3f, ink, bold = true)
        val details = listOfNotNull(entry.placeName, entry.note.takeIf { it.isNotBlank() }).joinToString(" · ")
        if (details.isNotBlank()) text(canvas, details.take(35), MARGIN + 82f, top + 29f, 7.5f, muted)
        val tag = if (entry.type == EntryType.INCOME) {
            incomeSourceOf(entry.incomeSource)?.label ?: "收入"
        } else categoryOf(entry.category).label
        text(canvas, tag, MARGIN + 340f, top + 21f, 8.5f, muted)
        val signed = formatSignedMoney(if (entry.type == EntryType.INCOME) entry.amountCents else -entry.amountCents)
        text(
            canvas,
            signed,
            PAGE_WIDTH - MARGIN - 12f,
            top + 21f,
            9.2f,
            if (entry.type == EntryType.INCOME) green else red,
            bold = true,
            alignRight = true
        )
        return bottom
    }

    private fun drawPageBackground(canvas: Canvas) = canvas.drawColor(warm)

    private fun drawFooter(canvas: Canvas, page: Int) {
        canvas.drawLine(MARGIN, PAGE_HEIGHT - 28f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 28f, Paint().apply { color = line; strokeWidth = 0.8f })
        text(canvas, "single entry · 让每一笔都有温度", MARGIN, PAGE_HEIGHT - 14f, 7.5f, muted)
        text(canvas, "$page", PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 14f, 7.5f, muted, alignRight = true)
    }

    private fun summaryFigure(canvas: Canvas, label: String, cents: Long, x: Float, y: Float, color: Int, signed: Boolean = false) {
        text(canvas, label, x, y, 9.5f, muted)
        text(canvas, if (signed) formatSignedMoney(cents) else "¥${money(cents)}", x, y + 27f, 17f, color, bold = true)
    }

    private fun roundRect(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float, radius: Float, color: Int) {
        canvas.drawRoundRect(RectF(left, top, right, bottom), radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    }

    private fun text(
        canvas: Canvas,
        value: String,
        x: Float,
        y: Float,
        size: Float,
        color: Int,
        bold: Boolean = false,
        alignRight: Boolean = false,
        letterSpacing: Float = 0f
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
            textAlign = if (alignRight) Paint.Align.RIGHT else Paint.Align.LEFT
            this.letterSpacing = letterSpacing
        }
        canvas.drawText(value, x, y, paint)
    }

    private fun drawWrappedText(canvas: Canvas, value: String, x: Float, y: Float, right: Float, size: Float, color: Int, lineHeight: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; this.color = color }
        var lineText = ""
        var lineY = y
        value.forEach { char ->
            val next = lineText + char
            if (x + paint.measureText(next) > right && lineText.isNotEmpty()) {
                canvas.drawText(lineText, x, lineY, paint)
                lineY += lineHeight
                lineText = char.toString()
            } else lineText = next
        }
        if (lineText.isNotEmpty()) canvas.drawText(lineText, x, lineY, paint)
    }

    private fun monthKey(timestamp: Long): String = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(timestamp))

    private fun monthLabel(key: String): String {
        val values = key.split('-')
        return if (values.size == 2) "${values[0]}年${values[1].toIntOrNull() ?: values[1]}月" else key
    }

    private fun money(cents: Long): String = String.format(Locale.CHINA, "%,.2f", cents / 100.0)

    private inline fun writeToDownloads(context: Context, fileName: String, writer: (java.io.OutputStream) -> Unit): ExportedDocument {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/single entry")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("无法在 Download 中创建报告")
            try {
                resolver.openOutputStream(uri, "w")?.use(writer) ?: error("无法写入 PDF")
                resolver.update(uri, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
            } catch (error: Throwable) {
                resolver.delete(uri, null, null)
                throw error
            }
            ExportedDocument("Download/single entry/$fileName", uri, "application/pdf")
        } else {
            @Suppress("DEPRECATION")
            val directory = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "single entry")
            if (!directory.exists() && !directory.mkdirs()) error("无法创建 Download/single entry")
            val file = File(directory, fileName).apply { outputStream().use(writer) }
            ExportedDocument(
                file.absolutePath,
                FileProvider.getUriForFile(context, "${context.packageName}.files", file),
                "application/pdf"
            )
        }
    }
}

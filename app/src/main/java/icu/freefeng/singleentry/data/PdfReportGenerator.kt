package icu.freefeng.singleentry.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import java.io.OutputStream
import kotlin.math.roundToInt

private const val PAGE_WIDTH = 595
private const val PAGE_HEIGHT = 842

internal val PdfStyle.paper: Int get() = when (this) {
    PdfStyle.CITRUS -> pdfColor("FFFCF6")
    PdfStyle.BLUE -> pdfColor("FFFFFF")
    PdfStyle.NOTEBOOK -> pdfColor("FBFBF3")
}

private val PdfStyle.accent: Int get() = when (this) {
    PdfStyle.CITRUS -> pdfColor("AE411D")
    PdfStyle.BLUE -> pdfColor("1B4DC8")
    PdfStyle.NOTEBOOK -> pdfColor("286049")
}

private fun drawCover(canvas: Canvas, snapshot: BillExportSnapshot, fonts: PdfFonts) {
    when (snapshot.pdfStyle) {
        PdfStyle.CITRUS -> drawCitrusCover(canvas, snapshot, fonts)
        PdfStyle.BLUE -> drawBlueCover(canvas, snapshot, fonts)
        PdfStyle.NOTEBOOK -> drawNotebookCover(canvas, snapshot, fonts)
    }
    val insight = pdfAnalysisText(snapshot)
    if (insight.isNotBlank()) {
        val ink = PdfInk(canvas, fonts)
        val (background, face) = when (snapshot.pdfStyle) {
            PdfStyle.BLUE -> pdfColor("F0F5FC") to fonts.sans
            PdfStyle.NOTEBOOK -> pdfColor("E6EFE4") to fonts.marker
            PdfStyle.CITRUS -> pdfColor("F6EBDD") to fonts.sans
        }
        val measure = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 11f; typeface = face }
        val lines = pdfAnalysisLines(insight) { text, start -> measure.breakText(text, start, text.length, true, 485f, null) }
        val lineHeight = minOf(17f, 77f / lines.size.coerceAtLeast(1))
        val top = 783f - 36f - lineHeight * lines.size
        val accent = snapshot.pdfStyle.accent
        ink.box(36f, top, 523f, 783f - top, background, if (snapshot.pdfStyle == PdfStyle.BLUE) 0f else 9f)
        ink.box(51f, top + 10f, 20f, 14f, accent, 4f)
        ink.text("AI", 61f, top + 17f, 9f, pdfColor("FFFFFF"), fonts.bold, Paint.Align.CENTER)
        ink.text("账单解读", 78f, top + 17f, 11f, accent, fonts.bold)
        lines.forEachIndexed { i, line ->
            ink.text(line, 52f, top + 28f + (i + .5f) * lineHeight, minOf(11f, lineHeight * .8f),
                pdfColor("293B37"), face, maxWidth = 488f)
        }
    }
}

private fun footer(canvas: Canvas, fonts: PdfFonts, snapshot: BillExportSnapshot, number: Int, budget: Long?) {
    val ink = PdfInk(canvas, fonts)
    val style = snapshot.pdfStyle
    val line = when (style) {
        PdfStyle.CITRUS -> "E0D8CB"
        PdfStyle.BLUE -> "CEDBEA"
        PdfStyle.NOTEBOOK -> "BDCFBE"
    }
    ink.line(36f, 794f, 559f, 794f, pdfColor(line))
    ink.text("single entry", 36f, 815f, 10f, style.accent,
        if (style == PdfStyle.BLUE) fonts.bold else fonts.serif, maxWidth = 67f)
    ink.text("${snapshot.range.start}   /   ${snapshot.range.end}", 111f, 815f, 8.8f, pdfColor("666B69"), fonts.sans)
    if (number == 1 && budget != null) {
        ink.text("月预算 ¥${pdfAmount(budget)}", 490f, 815f, 9f, style.accent, fonts.sans, Paint.Align.RIGHT, 218f)
    }
    ink.text(number.toString().padStart(2, '0'), 559f, 815f, 10f, style.accent, fonts.bold, Paint.Align.RIGHT)
}

internal fun BillExportSnapshot.usesNotebookColumns(): Boolean =
    pdfStyle == PdfStyle.NOTEBOOK && options.copy(aiAnalysis = false) != BillExportOptions.Analysis

/** A local first page, without opening the download destination or contacting the assistant. */
internal fun pdfStylePreview(context: Context, snapshot: BillExportSnapshot, style: PdfStyle, widthPx: Int): Bitmap {
    val width = widthPx.coerceIn(128, 960)
    val scale = width.toFloat() / PAGE_WIDTH
    val bitmap = Bitmap.createBitmap(width, (PAGE_HEIGHT * scale).roundToInt(), Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val fonts = PdfFonts.load(context)
    canvas.scale(scale, scale)
    canvas.drawColor(style.paper)
    val preview = snapshot.copy(pdfStyle = style, aiText = null)
    when {
        preview.options.includeSummary -> drawCover(canvas, preview, fonts)
        preview.usesNotebookColumns() -> drawNotebookPreview(canvas, preview, fonts)
        else -> drawLedgerPreview(canvas, preview, fonts)
    }
    footer(canvas, fonts, preview, 1, null)
    return bitmap
}

object PdfReportGenerator {
    internal fun writeReport(
        context: Context, snapshot: BillExportSnapshot, preferences: AppPreferences, output: OutputStream
    ) {
        val fonts = PdfFonts.load(context)
        val document = PdfDocument()
        val budget = snapshot.fullMonthBudget(preferences).takeIf { snapshot.options.includeSummary }
        var number = 0
        var page: PdfDocument.Page? = null
        fun finish() {
            val current = page ?: return
            footer(current.canvas, fonts, snapshot, number, budget)
            document.finishPage(current)
            page = null
        }
        fun newPage(): Canvas {
            finish()
            val next = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, ++number).create())
            page = next
            return next.canvas.apply { drawColor(snapshot.pdfStyle.paper) }
        }
        try {
            if (snapshot.options.includeSummary) drawCover(newPage(), snapshot, fonts)
            if (snapshot.usesNotebookColumns()) {
                drawNotebookDetails(snapshot, fonts, ::newPage)
            } else {
                drawLedgerDetails(snapshot, fonts, ::newPage)
            }
            finish()
            document.writeTo(output)
        } finally {
            page?.let { document.finishPage(it) }
            document.close()
        }
    }
}

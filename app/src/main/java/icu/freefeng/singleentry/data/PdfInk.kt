package icu.freefeng.singleentry.data

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import icu.freefeng.singleentry.R
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

internal fun pdfColor(hex: String): Int = hex.toInt(16) or (0xff shl 24)
internal fun pdfAmount(cents: Long): String = String.format(Locale.CHINA, "%,.2f", BigDecimal.valueOf(cents, 2))
internal fun pdfAverage(cents: Long, count: Int): String = pdfAmount(
    BigDecimal.valueOf(cents).divide(BigDecimal.valueOf(count.coerceAtLeast(1).toLong()), 0, RoundingMode.HALF_UP).longValueExact()
)

internal class PdfFonts(
    val hand: Typeface,
    val marker: Typeface,
    val serif: Typeface,
    val sans: Typeface,
    val bold: Typeface
) {
    companion object {
        fun load(context: Context) = PdfFonts(
            context.resources.getFont(R.font.xiaolai_regular),
            context.resources.getFont(R.font.lxgw_marker_gothic_regular),
            Typeface.create("serif", Typeface.BOLD), Typeface.DEFAULT, Typeface.DEFAULT_BOLD
        )
    }
}

/** Coordinates are A4 points. All baselines use the same optical centre as detail rows. */
internal class PdfInk(val canvas: Canvas, val fonts: PdfFonts) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bounds = Rect()

    fun text(
        value: String, x: Float, cy: Float, size: Float, color: Int, face: Typeface = fonts.sans,
        align: Paint.Align = Paint.Align.LEFT, maxWidth: Float = Float.MAX_VALUE
    ) {
        if (value.isBlank() || maxWidth <= 0f) return
        paint.apply {
            style = Paint.Style.FILL
            this.color = color
            typeface = face
            textSize = size
            textAlign = align
            textScaleX = 1f
        }
        val label = value.replace('\n', ' ').replace('\r', ' ')
        val width = paint.measureText(label)
        if (width > maxWidth) paint.textScaleX = maxWidth / width
        paint.getTextBounds(label, 0, label.length, bounds)
        canvas.drawText(label, x, pdfBaseline(cy, bounds.top, bounds.bottom), paint)
    }

    fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Int, width: Float = 0.6f) {
        paint.color = color
        paint.strokeWidth = width
        paint.style = Paint.Style.STROKE
        canvas.drawLine(x1, y1, x2, y2, paint)
    }

    private fun fill(color: Int): Paint = paint.apply {
        this.color = color
        style = Paint.Style.FILL
    }

    fun box(x: Float, y: Float, w: Float, h: Float, color: Int, radius: Float = 0f) {
        canvas.drawRoundRect(x, y, x + w, y + h, radius, radius, fill(color))
    }

    fun circle(x: Float, y: Float, r: Float, color: Int) {
        canvas.drawCircle(x, y, r, fill(color))
    }
}

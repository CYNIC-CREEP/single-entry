package icu.freefeng.singleentry.ui.screens

import androidx.compose.foundation.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight

/** Only used by bare meal entry titles, never listed in marker pickers. */
@Composable
internal fun PassiveMealIcon(marker: String, modifier: Modifier) {
    val ink = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary
    if (marker != "canteen") {
        val style = passiveMealGlyphStyle(MaterialTheme.typography.titleMedium)
        val resolvedTypeface by LocalFontFamilyResolver.current.resolve(
            fontFamily = style.fontFamily,
            fontWeight = style.fontWeight ?: FontWeight.Normal,
            fontStyle = style.fontStyle ?: FontStyle.Normal,
            fontSynthesis = FontSynthesis.None
        )
        val paint = remember(ink, resolvedTypeface) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ink.toArgb()
                textAlign = Paint.Align.CENTER
                typeface = resolvedTypeface as Typeface
            }
        }
        Canvas(modifier) {
            // An icon-sized glyph, not a body Text with inherited font padding/line height.
            paint.textSize = size.minDimension * .84f
            val width = paint.measureText(marker)
            if (width > size.width * .9f) paint.textSize *= size.width * .9f / width
            val metrics = paint.fontMetrics
            val baseline = passiveMealGlyphBaseline(size.height, metrics.ascent, metrics.descent)
            drawContext.canvas.nativeCanvas.drawText(marker, size.width / 2f, baseline, paint)
        }
        return
    }
    Canvas(modifier) {
        val unit = size.minDimension / 24f
        val x = (size.width - size.minDimension) / 2f
        val y = (size.height - size.minDimension) / 2f
        fun p(a: Float, b: Float) = Offset(x + a * unit, y + b * unit)
        fun line(a: Float, b: Float, c: Float, d: Float) =
            drawLine(ink, p(a, b), p(c, d), 1.4f * unit, StrokeCap.Round)
        drawRoundRect(accent.copy(alpha = .14f), p(4f, 5f), Size(16f * unit, 15f * unit), CornerRadius(2f * unit))
        drawRoundRect(ink, p(4f, 5f), Size(16f * unit, 15f * unit), CornerRadius(2f * unit), style = Stroke(1.3f * unit))
        line(3f, 9f, 21f, 9f)
        line(8f, 12f, 8f, 17f)
        line(6.5f, 11.5f, 6.5f, 14f); line(9.5f, 11.5f, 9.5f, 14f); line(6.5f, 14f, 9.5f, 14f)
        drawOval(accent, p(14f, 11.5f), Size(3f * unit, 4f * unit))
        line(15.5f, 15f, 15.5f, 18f)
    }
}

internal fun passiveMealGlyphBaseline(height: Float, ascent: Float, descent: Float): Float =
    height / 2f - (ascent + descent) / 2f

/** Keep the selected theme family; never synthesize the old square system bold face. */
internal fun passiveMealGlyphStyle(themeStyle: TextStyle): TextStyle =
    themeStyle.copy(fontSynthesis = FontSynthesis.None)

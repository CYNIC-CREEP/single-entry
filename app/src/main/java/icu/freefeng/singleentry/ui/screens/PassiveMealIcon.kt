package icu.freefeng.singleentry.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Only used by bare meal entry titles, never listed in marker pickers. */
@Composable
internal fun PassiveMealIcon(marker: String, modifier: Modifier) {
    val ink = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary
    if (marker != "canteen") {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text(marker, fontSize = 21.sp, fontWeight = FontWeight.SemiBold, color = ink, maxLines = 1)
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

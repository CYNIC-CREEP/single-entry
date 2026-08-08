package icu.freefeng.singleentry.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import icu.freefeng.singleentry.data.PlaceKind

@Composable
internal fun PlaceKindIcon(kind: PlaceKind, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val u = size.minDimension / 24f
        val ox = (size.width - size.minDimension) / 2f
        val oy = (size.height - size.minDimension) / 2f
        fun p(x: Float, y: Float) = Offset(ox + x * u, oy + y * u)
        fun s(w: Float, h: Float) = Size(w * u, h * u)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Color, width: Float = 1.35f) =
            drawLine(color, p(x1, y1), p(x2, y2), width * u, StrokeCap.Round)
        fun rect(x: Float, y: Float, w: Float, h: Float, color: Color, radius: Float = 1.5f, stroke: Boolean = false) =
            drawRoundRect(color, p(x, y), s(w, h), CornerRadius(radius * u), style = if (stroke) Stroke(1.25f * u) else Fill)
        val ink = Color(0xFF68452D)
        val orange = Color(0xFFF39A36)
        val gold = Color(0xFFFFC84B)
        when (kind) {
            PlaceKind.RESTAURANT -> {
                drawArc(orange, 0f, 180f, false, p(4f, 8f), s(16f, 11f), style = Stroke(1.8f * u, cap = StrokeCap.Round))
                line(5f, 13.5f, 19f, 13.5f, ink, 1.6f)
                repeat(3) { i -> line(8f + i * 4f, 5f, 8.5f + i * 3.5f, 12f, gold, 1.5f) }
                line(15f, 4f, 21f, 2.5f, ink, 1.4f)
                line(16f, 6f, 22f, 4.5f, ink, 1.4f)
            }
            PlaceKind.TEA_DRINK -> {
                val cup = Path().apply {
                    moveTo(p(6f, 5f).x, p(6f, 5f).y); lineTo(p(18f, 5f).x, p(18f, 5f).y)
                    lineTo(p(16f, 21f).x, p(16f, 21f).y); lineTo(p(8f, 21f).x, p(8f, 21f).y); close()
                }
                drawPath(cup, Color(0xFFFFE0A4)); drawPath(cup, ink, style = Stroke(1.25f * u))
                line(14f, 6f, 19f, 2f, Color(0xFF6DAA7C), 1.8f)
                repeat(4) { i -> drawCircle(Color(0xFF8B5A3C), 1.1f * u, p(9f + (i % 2) * 5f, 16f + (i / 2) * 3f)) }
            }
            PlaceKind.SUPERMARKET -> {
                rect(4f, 8f, 16f, 13f, Color(0xFFFFF0C7), 1.2f, true)
                repeat(4) { i -> rect(4f + i * 4f, 4f, 4f, 6f, if (i % 2 == 0) orange else Color(0xFF79B989), .6f, true) }
                rect(7f, 13f, 5f, 8f, Color(0xFFF7C76C), .6f, true)
                rect(14f, 12f, 4f, 4f, Color(0xFF92C7D8), .4f, true)
            }
            PlaceKind.BAKERY -> {
                val slice = Path().apply {
                    moveTo(p(5f, 19f).x, p(5f, 19f).y)
                    lineTo(p(19f, 19f).x, p(19f, 19f).y)
                    lineTo(p(17f, 7f).x, p(17f, 7f).y)
                    lineTo(p(8f, 7f).x, p(8f, 7f).y)
                    close()
                }
                drawPath(slice, Color(0xFFFFE2A8)); drawPath(slice, ink, style = Stroke(1.3f * u))
                rect(6f, 12f, 12f, 3f, Color(0xFFFFA06E), .7f)
                line(7f, 19f, 18f, 19f, Color(0xFFE48638), 1.7f)
                drawArc(Color(0xFFFFC84B), 180f, 180f, false, p(7f, 3f), s(11f, 8f), style = Fill)
                drawArc(ink, 180f, 180f, false, p(7f, 3f), s(11f, 8f), style = Stroke(1.15f * u))
                line(13f, 4f, 14f, 2f, Color(0xFF6DAA7C), 1.3f)
                drawCircle(Color(0xFFE7574E), 1.6f * u, p(12.5f, 4f))
            }
            PlaceKind.OTHER -> {
                val star = Path()
                repeat(10) { i ->
                    val angle = Math.toRadians(-90.0 + i * 36.0)
                    val radius = if (i % 2 == 0) 9f else 4f
                    val point = p(12f + (kotlin.math.cos(angle) * radius).toFloat(), 12f + (kotlin.math.sin(angle) * radius).toFloat())
                    if (i == 0) star.moveTo(point.x, point.y) else star.lineTo(point.x, point.y)
                }
                star.close(); drawPath(star, gold); drawPath(star, ink, style = Stroke(1.15f * u))
            }
        }
    }
}

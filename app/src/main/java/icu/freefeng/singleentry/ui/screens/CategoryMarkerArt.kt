package icu.freefeng.singleentry.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import kotlin.math.cos
import kotlin.math.sin

/** The same outline reads against a light or dark ledger tile. */
@Composable
internal fun categoryMarkerInk(): Color =
    categoryMarkerInkFor(MaterialTheme.colorScheme.surface)

internal fun categoryMarkerInkFor(surface: Color): Color {
    val darkInk = Color(0xFF343A42)
    val lightInk = Color(0xFFE1E4E8)
    val luminance = surface.luminance()
    return if (luminance < 0.19f) lightInk else darkInk
}

internal fun refinedCategoryMarkerKind(kind: String): String? = when (kind) {
    "groceries_other_use", "home_other" -> "other_use"
    "misc" -> "misc_flower"
    "home_meal", "malatang", "noodle_cup", "dry_noodle" -> kind
    else -> null
}

internal fun categoryMarkerAccent(groupId: String): Color = when (groupId) {
    "meals" -> Color(0xFFD77A52)
    "drinks" -> Color(0xFFBC758E)
    "groceries" -> Color(0xFF648DBD)
    "fresh" -> Color(0xFF659A74)
    "home_daily" -> Color(0xFF639A97)
    "appliances" -> Color(0xFF6F84A7)
    "fashion" -> Color(0xFFB97088)
    "travel" -> Color(0xFFCE9157)
    "digital" -> Color(0xFF6B80BC)
    "health" -> Color(0xFFCD7580)
    "housing" -> Color(0xFFAA866C)
    "social" -> Color(0xFFCB758A)
    "entertainment" -> Color(0xFF9677BF)
    "study" -> Color(0xFF5D89AC)
    "pets" -> Color(0xFFBC936C)
    "finance" -> Color(0xFFBE9D55)
    "subscriptions" -> Color(0xFF6486B0)
    else -> Color(0xFF958AA7)
}

internal fun categoryMarkerStroke(unit: Float, width: Float = 1.50f): Stroke =
    Stroke(width * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)

internal fun DrawScope.drawMarkerDisc(
    color: Color,
    radius: Float,
    center: Offset,
    ink: Color,
    outline: Stroke?
) {
    if (color.alpha > 0f) drawCircle(color, radius, center)
    if (outline != null) drawCircle(ink, radius, center, style = outline)
}

internal fun DrawScope.drawMarkerTile(
    color: Color,
    topLeft: Offset,
    extent: Size,
    cornerRadius: CornerRadius,
    ink: Color,
    outline: Stroke?
) {
    if (color.alpha > 0f) drawRoundRect(color, topLeft, extent, cornerRadius)
    if (outline != null) drawRoundRect(ink, topLeft, extent, cornerRadius, style = outline)
}

/** Clean silhouettes for crowded legacy artwork and the two common fallbacks. */
internal fun DrawScope.drawRefinedCategoryMarker(kind: String, ink: Color): Boolean {
    val unit = size.minDimension / 24f
    val origin = center - Offset(12f * unit, 12f * unit)
    val stroke = categoryMarkerStroke(unit, 1.58f)
    fun point(x: Float, y: Float) = origin + Offset(x * unit, y * unit)
    fun segment(x1: Float, y1: Float, x2: Float, y2: Float, color: Color = ink, width: Float = 1.45f) =
        drawLine(color, point(x1, y1), point(x2, y2), width * unit, StrokeCap.Round)
    fun inside(fill: Color, block: Path.() -> Unit) {
        val inkPath = Path().apply(block)
        drawPath(inkPath, fill)
        drawPath(inkPath, ink, style = stroke)
    }
    fun Path.move(x: Float, y: Float) = point(x, y).let { moveTo(it.x, it.y) }
    fun Path.to(x: Float, y: Float) = point(x, y).let { lineTo(it.x, it.y) }
    fun Path.curve(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
        val a = point(x1, y1)
        val b = point(x2, y2)
        val c = point(x3, y3)
        cubicTo(a.x, a.y, b.x, b.y, c.x, c.y)
    }
    when (kind) {
        "other_use" -> {
            inside(Color(0xFFFFC951)) {
                repeat(10) { i ->
                    val angle = Math.toRadians(i * 36.0 - 90.0)
                    val radius = if (i % 2 == 0) 8.7f else 4.25f
                    val x = 12f + cos(angle).toFloat() * radius
                    val y = 12f + sin(angle).toFloat() * radius
                    if (i == 0) move(x, y) else to(x, y)
                }
                close()
            }
            segment(9f, 10f, 10.8f, 8.4f, Color(0xFFFFEEA0), 1.25f)
        }
        "misc_flower" -> {
            segment(12f, 12f, 12f, 21f, ink)
            inside(Color(0xFF87AF89)) {
                move(12f, 18.8f); curve(14f, 15f, 17f, 15.3f, 19f, 16.4f)
                curve(17.5f, 19.4f, 14.3f, 19.9f, 12f, 18.8f); close()
            }
            inside(Color(0xFFC6B3D7)) {
                move(12f, 4.3f)
                curve(15.6f, 1.3f, 18.1f, 4.3f, 17.4f, 7.4f)
                curve(21f, 8.9f, 19.1f, 13.8f, 15.3f, 13.7f)
                curve(14.6f, 17f, 9.6f, 17f, 8.7f, 13.7f)
                curve(4.9f, 13.9f, 3.1f, 9.4f, 6.5f, 7.5f)
                curve(6f, 4.4f, 8.6f, 1.5f, 12f, 4.3f); close()
            }
            drawMarkerDisc(Color(0xFFFFC951), 2.5f * unit, point(12f, 10f), ink, categoryMarkerStroke(unit, 1.25f))
        }
        "home_meal", "malatang" -> {
            val hot = kind == "malatang"
            val bowl = if (hot) Color(0xFFE99377) else Color(0xFFA4C6A0)
            if (hot) {
                segment(14f, 10.5f, 18.4f, 3.7f); segment(16.8f, 10.3f, 21.2f, 4.3f)
                drawMarkerDisc(Color(0xFFF8CB60), 2.3f * unit, point(9.2f, 8.5f), ink, categoryMarkerStroke(unit, 1.3f))
            } else {
                inside(Color(0xFFF7EBCF)) {
                    move(5.4f, 10.5f); curve(6.5f, 6.4f, 8.5f, 5.2f, 11.8f, 5.2f)
                    curve(15.3f, 5.2f, 17.4f, 7.4f, 18.6f, 10.5f); close()
                }
                segment(10.1f, 7.5f, 12.6f, 7.5f, Color(0xFFE0AE5F), 1.4f)
            }
            inside(bowl) {
                move(4f, 10.7f); to(20f, 10.7f)
                curve(19.3f, 15.8f, 16.4f, 19.3f, 12f, 19.3f)
                curve(7.6f, 19.3f, 4.7f, 15.8f, 4f, 10.7f); close()
            }
            segment(9.3f, 21f, 14.7f, 21f)
        }
        "noodle_cup" -> {
            inside(Color(0xFFE9AB9C)) {
                move(5.5f, 9.2f); to(18.5f, 9.2f); to(16.6f, 20.3f); to(7.4f, 20.3f); close()
            }
            segment(4.6f, 9.2f, 19.4f, 9.2f, ink, 1.7f)
            segment(9.8f, 14.7f, 14.2f, 14.7f, Color(0xFFFFE8CF), 2f)
            val steam = Path().apply {
                move(9.3f, 6.8f); curve(7.4f, 4.5f, 11f, 4.5f, 9.5f, 2.9f)
                move(14.1f, 6.8f); curve(12.1f, 4.5f, 15.9f, 4.5f, 14.3f, 2.9f)
            }
            drawPath(steam, ink, style = categoryMarkerStroke(unit, 1.28f))
        }
        "dry_noodle" -> {
            inside(Color(0xFFF8D57D)) {
                move(7.2f, 3.6f); to(16.8f, 3.6f); to(19.2f, 18.7f)
                curve(19.3f, 20f, 18.8f, 20.6f, 17.4f, 20.6f)
                to(6.6f, 20.6f); curve(5.2f, 20.6f, 4.7f, 20f, 4.8f, 18.7f); close()
            }
            segment(6.2f, 13.6f, 17.8f, 13.6f, ink, 1.65f)
            for (x in listOf(9.3f, 12f, 14.7f)) segment(x, 7.2f, x, 11f)
        }
        else -> return false
    }
    return true
}

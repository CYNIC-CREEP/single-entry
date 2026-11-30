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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import icu.freefeng.singleentry.data.multiExpenseGroupIdOfCategory
import icu.freefeng.singleentry.data.multiExpenseGroupOf
import icu.freefeng.singleentry.data.multiExpenseItemOf

@Composable
internal fun MultiLevelMarkerIcon(value: String, modifier: Modifier = Modifier) {
    val item = multiExpenseItemOf(value)
    if (item != null) {
        MultiLevelLeafIcon(item, modifier)
        return
    }
    val groupId = multiExpenseGroupIdOfCategory(value) ?: value.removePrefix("group:")
    val kind = multiExpenseGroupOf(groupId)?.iconKind ?: "misc"
    val accent = categoryMarkerAccent(groupId)
    val ink = categoryMarkerInk()

    Canvas(modifier) {
        when (kind) {
            "meal" -> drawRefinedCategoryMarker("home_meal", ink)
            "misc" -> drawRefinedCategoryMarker("misc_flower", ink)
            else -> drawCategoryGroup(kind, accent, ink)
        }
    }
}

/** Draw in 24 unit silhouettes so the details stay consistent at picker and ledger sizes. */
private fun DrawScope.drawCategoryGroup(kind: String, accent: Color, ink: Color) {
    val extent = size.minDimension
    withTransform({
        translate((size.width - extent) / 2f, (size.height - extent) / 2f)
        scale(extent / 24f, extent / 24f, Offset.Zero)
    }) {
        val outline = categoryMarkerStroke(1f)
        val tint = accent.copy(alpha = .35f)
        val cream = Color(0xFFFFE6B8)
        fun shape(fill: Color, points: Path.() -> Unit) {
            val path = Path().apply(points)
            drawPath(path, fill)
            drawPath(path, ink, style = outline)
        }
        fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Color = ink, width: Float = 1.45f) =
            drawLine(color, Offset(x1, y1), Offset(x2, y2), width, StrokeCap.Round)
        fun dot(x: Float, y: Float, radius: Float, color: Color = accent, border: Boolean = false) =
            drawMarkerDisc(color, radius, Offset(x, y), ink, outline.takeIf { border })
        fun tile(x: Float, y: Float, w: Float, h: Float, fill: Color = tint, corner: Float = 1.5f, border: Boolean = true) =
            drawMarkerTile(fill, Offset(x, y), Size(w, h), CornerRadius(corner), ink, outline.takeIf { border })
        fun arc(x: Float, y: Float, w: Float, h: Float, start: Float, sweep: Float, color: Color = ink) =
            drawArc(color, start, sweep, false, Offset(x, y), Size(w, h), style = outline)

        when (kind) {
            "drink" -> {
                shape(tint) {
                    moveTo(7f, 7f); lineTo(17f, 7f); lineTo(15.5f, 20f); lineTo(8.5f, 20f); close()
                }
                line(13.8f, 8f, 17.3f, 3.4f, accent, 1.8f)
                dot(10.1f, 12.5f, 1f)
                dot(13.8f, 15.8f, .85f)
            }
            "cart" -> {
                line(3.7f, 5f, 6f, 5f)
                line(6f, 5f, 8.3f, 15.5f)
                line(8.3f, 15.5f, 18.7f, 15.5f)
                shape(tint) {
                    moveTo(6.8f, 7.1f); lineTo(20.6f, 7.1f); lineTo(18.8f, 13.1f); lineTo(8.2f, 13.1f); close()
                }
                dot(10f, 19.1f, 1.3f)
                dot(17.4f, 19.1f, 1.3f)
            }
            "fresh" -> {
                shape(Color(0xFFED928A)) {
                    moveTo(10.1f, 8.3f)
                    cubicTo(6.4f, 5.1f, 2.4f, 8f, 3.3f, 13.6f)
                    cubicTo(4.1f, 18.9f, 7.1f, 21.1f, 10.1f, 19.6f)
                    cubicTo(13.3f, 21.1f, 17.2f, 17.2f, 17.2f, 12.5f)
                    cubicTo(17.2f, 8.1f, 14f, 6.2f, 10.1f, 8.3f); close()
                }
                line(10.1f, 8.1f, 10.9f, 4.5f)
                shape(Color(0xFF86B686)) {
                    moveTo(10.7f, 6.5f)
                    cubicTo(11.7f, 3.5f, 14.4f, 2.4f, 17.5f, 3.5f)
                    cubicTo(16f, 6.4f, 13.1f, 7.4f, 10.7f, 6.5f); close()
                }
                arc(5.8f, 9.7f, 3.9f, 5.4f, 168f, 70f, Color(0xFFFFC5AE))
                dot(17.7f, 16.8f, 3.7f, Color(0xFFF4C57B), border = true)
                dot(18.7f, 15.6f, .65f, Color(0xFFFFE2A4))
            }
            "home" -> {
                tile(4.5f, 4.3f, 6.6f, 12.5f, Color(0xFFBCDDD3))
                tile(5.4f, 2.6f, 4.8f, 2.9f, Color(0xFF86B5AE), .7f)
                line(6.4f, 10f, 9.4f, 10f, accent, 1.5f)
                line(16.2f, 8.1f, 19.6f, 4.6f)
                tile(16.3f, 7.9f, 4.1f, 8f, Color(0xFFF2C780), 1f)
                shape(Color(0xFF95C4BA)) {
                    moveTo(3.7f, 12.2f); lineTo(20.3f, 12.2f)
                    lineTo(19f, 19.3f)
                    cubicTo(18.8f, 20.1f, 18.3f, 20.6f, 17.3f, 20.6f); lineTo(6.7f, 20.6f)
                    cubicTo(5.7f, 20.6f, 5.2f, 20.1f, 5f, 19.3f); close()
                }
                line(8.5f, 16.3f, 15.5f, 16.3f, Color(0xFFD7EEE6), 2f)
            }
            "appliance" -> {
                tile(5.5f, 3f, 13f, 17.8f, Color(0xFFBCD1DD), 2f)
                line(6f, 9.2f, 18f, 9.2f)
                line(8.3f, 5.2f, 8.3f, 7.1f)
                line(8.3f, 11.7f, 8.3f, 15.2f)
                tile(12.8f, 11.4f, 3.2f, 3.4f, Color(0xFFF0CC79), .6f, border = false)
                line(8f, 21.1f, 8f, 22f)
                line(16f, 21.1f, 16f, 22f)
            }
            "fashion" -> {
                shape(Color(0xFFE4A9BB)) {
                    moveTo(8f, 4.6f); lineTo(4f, 6.5f); lineTo(2.9f, 11f); lineTo(7f, 12.1f)
                    lineTo(7f, 20f); lineTo(17f, 20f); lineTo(17f, 12.1f); lineTo(21.1f, 11f)
                    lineTo(20f, 6.5f); lineTo(16f, 4.6f)
                    cubicTo(14.1f, 7.7f, 9.9f, 7.7f, 8f, 4.6f); close()
                }
                arc(8f, 3.6f, 8f, 5.7f, 20f, 140f)
                tile(12.9f, 11.1f, 2.4f, 2.6f, Color(0xFFFFD2CB), .5f, border = false)
            }
            "travel" -> {
                arc(8.5f, 3.1f, 7f, 7f, 180f, 180f)
                tile(4.5f, 7.4f, 15f, 12.1f, Color(0xFFF1BD83), 2.2f)
                line(8.4f, 8f, 8.4f, 18.8f)
                line(15.6f, 8f, 15.6f, 18.8f)
                line(6.8f, 20f, 6.8f, 21.3f)
                line(17.2f, 20f, 17.2f, 21.3f)
                tile(10.7f, 12.1f, 3.1f, 3.8f, Color(0xFFFCE3AC), .5f, border = false)
            }
            "digital" -> {
                tile(5.1f, 3f, 10.9f, 17.6f, Color(0xFFAEBEE0), 2.2f)
                tile(7.3f, 6.2f, 6.5f, 9.6f, Color(0xFFE1E8F6), .9f, border = false)
                dot(10.6f, 18f, .68f, ink)
                dot(17.7f, 14f, 3f, Color(0xFF89B49D), border = true)
                line(16.7f, 14f, 18.7f, 14f, Color(0xFFE8F1D1), 1.1f)
            }
            "health" -> {
                tile(8.2f, 3.7f, 7.6f, 5.1f, Color.Transparent, 1.3f)
                tile(3.6f, 7.6f, 16.8f, 12.9f, tint, 2.4f)
                line(12f, 10.7f, 12f, 17.5f, accent, 2.9f)
                line(8.6f, 14.1f, 15.4f, 14.1f, accent, 2.9f)
            }
            "housing" -> {
                tile(5.5f, 9.6f, 13f, 11f, cream, 1f)
                shape(Color(0xFFC28D76)) {
                    moveTo(3.1f, 10.3f); lineTo(12f, 3.1f); lineTo(20.9f, 10.3f); close()
                }
                tile(8f, 12.3f, 3.3f, 3.6f, Color(0xFFABC7CF), .65f)
                tile(13.3f, 13.8f, 3.1f, 6.8f, Color(0xFFBE9A79), .65f)
            }
            "gift" -> {
                arc(6f, 3.1f, 6f, 7f, 155f, 210f, accent)
                arc(12f, 3.1f, 6f, 7f, 145f, 210f, accent)
                tile(5f, 9.5f, 14f, 10.6f, tint, 1.5f)
                tile(3.9f, 7.8f, 16.2f, 4.1f, Color(0xFFF0BEC7), .9f)
                line(12f, 8.5f, 12f, 19.5f, accent, 2.2f)
            }
            "fun" -> {
                shape(Color(0xFFC5B4E2)) {
                    moveTo(7.6f, 7.6f); lineTo(16.4f, 7.6f)
                    cubicTo(19.4f, 7.6f, 21.1f, 11.4f, 21.6f, 15f)
                    cubicTo(22.1f, 17.6f, 20.1f, 19.3f, 17.8f, 17.5f)
                    lineTo(15.7f, 15.8f); lineTo(8.3f, 15.8f); lineTo(6.2f, 17.5f)
                    cubicTo(3.9f, 19.3f, 1.9f, 17.6f, 2.4f, 15f)
                    cubicTo(2.9f, 11.4f, 4.6f, 7.6f, 7.6f, 7.6f); close()
                }
                line(6f, 12.1f, 10.2f, 12.1f)
                line(8.1f, 10f, 8.1f, 14.2f)
                dot(16.2f, 10.9f, 1f, Color(0xFF755A9A))
                dot(18.1f, 13.1f, .9f, Color(0xFFF4DC8A))
            }
            "study" -> {
                tile(4.7f, 4.1f, 11.2f, 16.3f, Color(0xFFA9CDD8), 1.4f)
                line(7.6f, 4.7f, 7.6f, 19.7f)
                line(10.1f, 8.2f, 13.5f, 8.2f)
                line(10.1f, 11.4f, 12.1f, 11.4f, accent, 1.3f)
                shape(Color(0xFFF2C477)) {
                    moveTo(11.6f, 18.8f); lineTo(12.3f, 15.2f)
                    lineTo(19.3f, 7.2f); lineTo(22.1f, 9.6f)
                    lineTo(15.1f, 17.6f); close()
                }
                line(17.9f, 8.9f, 20.4f, 11.2f)
            }
            "pet" -> {
                dot(5.8f, 9.8f, 2f, Color(0xFFD2A67F), border = true)
                dot(9.6f, 6.2f, 2f, Color(0xFFE2BB95), border = true)
                dot(14.4f, 6.2f, 2f, Color(0xFFE2BB95), border = true)
                dot(18.2f, 9.8f, 2f, Color(0xFFD2A67F), border = true)
                shape(Color(0xFFE8C6A4)) {
                    moveTo(7.2f, 15.2f)
                    cubicTo(9.9f, 11.2f, 14.1f, 11.2f, 16.8f, 15.2f)
                    cubicTo(19.4f, 19f, 16.9f, 21.4f, 13.9f, 20.1f)
                    cubicTo(12.8f, 19.4f, 11.2f, 19.4f, 10.1f, 20.1f)
                    cubicTo(7.1f, 21.4f, 4.6f, 19f, 7.2f, 15.2f); close()
                }
            }
            "finance" -> {
                shape(Color(0xFFA0B9BB)) {
                    moveTo(10.1f, 3.2f); lineTo(17.6f, 6.3f); lineTo(17.6f, 10.1f)
                    cubicTo(17.6f, 14.9f, 14.5f, 17.1f, 10.1f, 20.1f)
                    cubicTo(5.7f, 17.1f, 2.6f, 14.9f, 2.6f, 10.1f); lineTo(2.6f, 6.3f); close()
                }
                line(6.6f, 10.4f, 9.1f, 12.9f)
                line(9.1f, 12.9f, 13.4f, 8.4f)
                dot(17f, 16.4f, 4.2f, Color(0xFFF2CA70), border = true)
                line(17f, 14.4f, 17f, 18.4f, Color(0xFF825D2F), 1.25f)
            }
            "subscription" -> {
                tile(3.6f, 4.5f, 16.8f, 14.6f, Color(0xFFB5CDE3), 2f)
                line(4.2f, 8.6f, 19.8f, 8.6f)
                dot(6.2f, 6.5f, .7f, ink)
                dot(8.6f, 6.5f, .7f, ink)
                arc(8.5f, 10.4f, 7f, 6.1f, 205f, 290f)
                shape(cream) {
                    moveTo(15.5f, 10.7f); lineTo(15.9f, 14.1f); lineTo(12.8f, 12.8f); close()
                }
            }
            else -> drawRefinedCategoryMarker("other_use", ink)
        }
    }
}

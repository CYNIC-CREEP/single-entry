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
            "fashion" -> drawIllustratedCategoryMarker("fashion_group", ink)
            "pet" -> drawIllustratedCategoryMarker("pets_group", ink)
            "fresh" -> drawIllustratedCategoryMarker("fresh_group", ink)
            "drink" -> drawIllustratedCategoryMarker("drink_group", ink)
            "study" -> drawIllustratedCategoryMarker("study_group", ink)
            "gift" -> drawIllustratedCategoryMarker("social_group", ink)
            "cart" -> drawIllustratedCategoryMarker("grocery_group", ink)
            "home" -> drawIllustratedCategoryMarker("home_group", ink)
            "appliance" -> drawIllustratedCategoryMarker("appliance_group", ink)
            "health" -> drawIllustratedCategoryMarker("health_group", ink)
            "digital" -> drawIllustratedCategoryMarker("digital_group", ink)
            "housing" -> drawIllustratedCategoryMarker("housing_group", ink)
            "finance" -> drawIllustratedCategoryMarker("finance_group", ink)
            "fun" -> drawIllustratedCategoryMarker("entertainment_group", ink)
            "subscription" -> drawIllustratedCategoryMarker("subscription_group", ink)
            "meal" -> drawRefinedCategoryMarker("home_meal", ink)
            "misc" -> drawIllustratedCategoryMarker("misc_group", ink)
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
            "travel" -> {
                arc(8.5f, 3.1f, 7f, 7f, 180f, 180f)
                tile(4.5f, 7.4f, 15f, 12.1f, Color(0xFFF1BD83), 2.2f)
                line(8.4f, 8f, 8.4f, 18.8f)
                line(15.6f, 8f, 15.6f, 18.8f)
                line(6.8f, 20f, 6.8f, 21.3f)
                line(17.2f, 20f, 17.2f, 21.3f)
                tile(10.7f, 12.1f, 3.1f, 3.8f, Color(0xFFFCE3AC), .5f, border = false)
            }
            else -> drawRefinedCategoryMarker("other_use", ink)
        }
    }
}

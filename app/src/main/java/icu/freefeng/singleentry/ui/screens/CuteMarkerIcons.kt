package icu.freefeng.singleentry.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.LedgerEntry
import icu.freefeng.singleentry.data.categoryOf
import icu.freefeng.singleentry.data.canonicalIncomeSource
import icu.freefeng.singleentry.data.incomeSourceOf
import icu.freefeng.singleentry.data.isMultiExpenseCategory
import icu.freefeng.singleentry.data.passiveMealMarkerOf

internal val LocalMarkerStyle = staticCompositionLocalOf { 1 }

/**
 * Original code-drawn marker set. Every visible income/expense marker is made
 * from the same soft badge, rounded strokes and tiny face details so it stays
 * crisp and aligned without depending on a device emoji font.
 */
@Composable
internal fun CuteMarkerIcon(
    markerKey: String,
    modifier: Modifier = Modifier.size(22.dp)
) {
    if (markerKey.startsWith("passive-meal:")) {
        PassiveMealIcon(markerKey.removePrefix("passive-meal:"), modifier)
        return
    }
    val expenseValue = markerKey.takeIf { it.startsWith("expense:") }?.removePrefix("expense:")
    if (expenseValue != null && isMultiExpenseCategory(expenseValue)) {
        MultiLevelMarkerIcon(expenseValue, modifier)
        return
    }
    if (LocalMarkerStyle.current == 0) {
        val emoji = when {
            markerKey == "note" -> "📝"
            expenseValue != null -> categoryOf(expenseValue).emoji
            markerKey.startsWith("income:") -> {
                val source = markerKey.removePrefix("income:")
                incomeSourceOf(source)?.emoji ?: categoryOf("income").emoji
            }
            else -> "✨"
        }
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            androidx.compose.material3.Text(emoji, fontSize = 18.sp, maxLines = 1)
        }
        return
    }
    val palette = cutePalette(markerKey)
    Canvas(modifier) {
        val u = size.minDimension / 24f
        val dx = (size.width - size.minDimension) / 2f
        val dy = (size.height - size.minDimension) / 2f
        fun point(x: Float, y: Float) = Offset(dx + x * u, dy + y * u)
        fun extent(w: Float, h: Float) = Size(w * u, h * u)
        fun rr(x: Float, y: Float, w: Float, h: Float, color: Color = palette.main, radius: Float = 2.4f, stroke: Boolean = false) {
            drawRoundRect(
                color = color,
                topLeft = point(x, y),
                size = extent(w, h),
                cornerRadius = CornerRadius(radius * u),
                style = if (stroke) Stroke(width = 1.15f * u) else androidx.compose.ui.graphics.drawscope.Fill
            )
        }
        fun circle(x: Float, y: Float, r: Float, color: Color = palette.main, stroke: Boolean = false) {
            drawCircle(
                color = color,
                radius = r * u,
                center = point(x, y),
                style = if (stroke) Stroke(width = 1.15f * u) else androidx.compose.ui.graphics.drawscope.Fill
            )
        }
        fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Color = palette.ink, width: Float = 1.35f) {
            drawLine(color, point(x1, y1), point(x2, y2), width * u, StrokeCap.Round)
        }
        fun oval(x: Float, y: Float, w: Float, h: Float, color: Color = palette.main, stroke: Boolean = false) {
            drawOval(
                color = color,
                topLeft = point(x, y),
                size = extent(w, h),
                style = if (stroke) Stroke(width = 1.1f * u) else androidx.compose.ui.graphics.drawscope.Fill
            )
        }
        fun arc(
            color: Color,
            startAngle: Float,
            sweepAngle: Float,
            x: Float,
            y: Float,
            w: Float,
            h: Float,
            width: Float = 1.2f
        ) {
            drawArc(
                color = color,
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = point(x, y),
                size = extent(w, h),
                style = Stroke(width * u, cap = StrokeCap.Round)
            )
        }
        fun face(x: Float = 12f, y: Float = 14f, scale: Float = 1f) {
            circle(x - 2.1f * scale, y, .58f * scale, palette.ink)
            circle(x + 2.1f * scale, y, .58f * scale, palette.ink)
            circle(x - 3.8f * scale, y + 1.25f * scale, .75f * scale, palette.blush.copy(alpha = .72f))
            circle(x + 3.8f * scale, y + 1.25f * scale, .75f * scale, palette.blush.copy(alpha = .72f))
            drawArc(
                color = palette.ink,
                startAngle = 18f,
                sweepAngle = 144f,
                useCenter = false,
                topLeft = point(x - 1.35f * scale, y + .25f * scale),
                size = extent(2.7f * scale, 2f * scale),
                style = Stroke(width = .85f * u, cap = StrokeCap.Round)
            )
        }
        fun leaf(x: Float, y: Float, rotation: Float = -28f, color: Color = palette.accent) {
            rotate(rotation, point(x, y)) { oval(x - 1.6f, y - .75f, 3.2f, 1.5f, color) }
        }
        fun sparkle(x: Float, y: Float, r: Float = 2f, color: Color = palette.accent) {
            line(x - r, y, x + r, y, color, .9f)
            line(x, y - r, x, y + r, color, .9f)
            circle(x, y, .55f, color)
        }

        drawCircle(palette.background, 11.1f * u, point(12f, 12f))
        drawCircle(
            color = Color.White.copy(alpha = .5f),
            radius = 10.1f * u,
            center = point(12f, 12f),
            style = Stroke(width = .75f * u)
        )

        when (markerKey) {
            "expense:meal" -> {
                rr(4.2f, 6.2f, 15.6f, 12.5f, radius = 3.2f)
                rr(6f, 8f, 5.2f, 4.1f, palette.cream, 1.3f)
                circle(15.6f, 10.1f, 2.05f, palette.accent)
                line(12.3f, 7.8f, 12.3f, 17.1f, palette.cream, .85f)
                face(12f, 15.3f, .72f)
            }
            "expense:snack" -> {
                circle(12f, 12.2f, 7.1f)
                listOf(8f to 9f, 14.9f to 8.4f, 16.2f to 14.3f, 9.2f to 16f).forEach { (x, y) -> circle(x, y, .9f, palette.accent) }
                face(12f, 12.4f, .72f)
            }
            "expense:drink" -> {
                rr(7f, 7.6f, 10f, 11.1f, radius = 2.2f)
                line(9.2f, 4.4f, 14.5f, 9f, palette.accent, 1.45f)
                line(6.5f, 7.4f, 17.5f, 7.4f, palette.ink, 1f)
                circle(10f, 16f, .75f, palette.accent)
                circle(14.2f, 15.8f, .75f, palette.accent)
                face(12f, 12.2f, .65f)
            }
            "expense:grain" -> {
                rr(5.4f, 7.2f, 13.2f, 11.9f, radius = 3.1f)
                line(7f, 8.9f, 17f, 8.9f, palette.accent, 1f)
                repeat(5) { index ->
                    val row = index / 3
                    val col = index % 3
                    rotate(-25f, point(9f + col * 3.2f + row, 12.6f + row * 3f)) {
                        oval(8.2f + col * 3.2f + row, 11.5f + row * 3f, 1.7f, 2.7f, palette.cream)
                    }
                }
                face(12f, 16.4f, .55f)
            }
            "expense:cake" -> {
                val cake = Path().apply { moveTo(point(5.3f, 16.8f).x, point(5.3f, 16.8f).y); lineTo(point(18.7f, 16.8f).x, point(18.7f, 16.8f).y); lineTo(point(15.2f, 7f).x, point(15.2f, 7f).y); close() }
                drawPath(cake, palette.main)
                line(7f, 13.5f, 17.4f, 13.5f, palette.cream, 1.15f)
                circle(14.7f, 6.2f, 1.45f, palette.accent)
                leaf(16.2f, 5.1f)
                face(12.2f, 14.9f, .62f)
            }
            "expense:bread" -> {
                rr(5f, 7f, 14f, 11.2f, radius = 4.2f)
                repeat(3) { line(8.2f + it * 3.8f, 8.5f, 7.1f + it * 3.8f, 11.1f, palette.cream, 1.1f) }
                face(12f, 14.3f, .72f)
            }
            "expense:fruit" -> {
                circle(12f, 13.1f, 6.3f)
                line(12.1f, 6.8f, 13.2f, 4.9f, palette.ink, 1.1f)
                leaf(15f, 5.3f, 18f)
                line(7.3f, 10f, 16.7f, 10f, palette.cream.copy(alpha = .75f), .8f)
                face(12f, 14f, .72f)
            }
            "expense:seasoning" -> {
                rr(7.3f, 8f, 9.4f, 10.7f, radius = 2.2f)
                rr(8.4f, 5.2f, 7.2f, 3.5f, palette.accent, 1.2f)
                repeat(3) { circle(10f + it * 2f, 6.6f, .42f, palette.cream) }
                face(12f, 14f, .68f)
            }
            "expense:shopping" -> {
                rr(5.4f, 8.4f, 13.2f, 10.5f, radius = 2.5f)
                arc(palette.ink, 180f, 180f, 8.2f, 4.5f, 7.6f, 7f, 1.3f)
                face(12f, 14f, .72f)
            }
            "expense:souvenir" -> {
                rr(5.2f, 9f, 13.6f, 9.8f, radius = 2f)
                rr(4.5f, 7.3f, 15f, 3.1f, palette.accent, 1.3f)
                line(12f, 7.5f, 12f, 18.2f, palette.cream, 1.05f)
                oval(7.4f, 4.8f, 4.8f, 3.8f, palette.main, true)
                oval(11.8f, 4.8f, 4.8f, 3.8f, palette.main, true)
                face(12f, 14.3f, .58f)
            }
            "expense:accessories" -> {
                arc(palette.main, 185f, 170f, 5.2f, 4.8f, 13.6f, 12.6f, 1.45f)
                val gem = Path().apply { moveTo(point(12f, 13f).x, point(12f, 13f).y); lineTo(point(15f, 15.6f).x, point(15f, 15.6f).y); lineTo(point(12f, 19.1f).x, point(12f, 19.1f).y); lineTo(point(9f, 15.6f).x, point(9f, 15.6f).y); close() }
                drawPath(gem, palette.accent)
                circle(10.7f, 15.6f, .4f, palette.cream)
                circle(13.3f, 15.6f, .4f, palette.cream)
            }
            "expense:household" -> {
                circle(12f, 11f, 6.8f, palette.main)
                circle(12f, 11f, 5.15f, palette.cream)
                arc(Color.White.copy(alpha = .85f), 205f, 68f, 8f, 7f, 8f, 8f, 1.15f)
                line(12f, 17.8f, 12f, 20f, palette.ink, 1.2f)
                line(9.4f, 20f, 14.6f, 20f, palette.ink, 1.2f)
                face(12f, 12.3f, .55f)
            }
            "expense:clothing" -> {
                val shirt = Path().apply { moveTo(point(8f, 6f).x, point(8f, 6f).y); lineTo(point(4.4f, 9.2f).x, point(4.4f, 9.2f).y); lineTo(point(7.1f, 12f).x, point(7.1f, 12f).y); lineTo(point(8.2f, 10.8f).x, point(8.2f, 10.8f).y); lineTo(point(8.2f, 18.8f).x, point(8.2f, 18.8f).y); lineTo(point(15.8f, 18.8f).x, point(15.8f, 18.8f).y); lineTo(point(15.8f, 10.8f).x, point(15.8f, 10.8f).y); lineTo(point(16.9f, 12f).x, point(16.9f, 12f).y); lineTo(point(19.6f, 9.2f).x, point(19.6f, 9.2f).y); lineTo(point(16f, 6f).x, point(16f, 6f).y); close() }
                drawPath(shirt, palette.main)
                arc(palette.cream, 0f, 180f, 9.3f, 5.1f, 5.4f, 4f)
                face(12f, 14.5f, .58f)
            }
            "expense:mending" -> {
                rr(6.2f, 8.2f, 9.4f, 9.4f, radius = 2f)
                line(8f, 10f, 14f, 16f, palette.cream, 1f)
                line(14f, 10f, 8f, 16f, palette.cream, 1f)
                rotate(30f, point(17.5f, 7.5f)) {
                    line(17.5f, 3.8f, 17.5f, 12f, palette.ink, .85f)
                    oval(16.9f, 3.5f, 1.2f, 1.8f, palette.accent, true)
                }
                face(10.9f, 14f, .45f)
            }
            "expense:hat" -> {
                rr(7.1f, 7f, 9.8f, 8.2f, radius = 4f)
                rr(4.4f, 14f, 15.2f, 3.2f, palette.accent, 1.6f)
                line(8.3f, 11f, 15.7f, 11f, palette.cream, 1f)
                face(12f, 13.3f, .55f)
            }
            "expense:shoes" -> {
                val shoe = Path().apply { moveTo(point(5f, 13f).x, point(5f, 13f).y); lineTo(point(9.4f, 13f).x, point(9.4f, 13f).y); lineTo(point(11.5f, 8f).x, point(11.5f, 8f).y); lineTo(point(14f, 9f).x, point(14f, 9f).y); lineTo(point(15f, 12.7f).x, point(15f, 12.7f).y); lineTo(point(19f, 14.5f).x, point(19f, 14.5f).y); lineTo(point(19f, 17f).x, point(19f, 17f).y); lineTo(point(5f, 17f).x, point(5f, 17f).y); close() }
                drawPath(shoe, palette.main)
                line(8f, 18.2f, 18f, 18.2f, palette.ink, 1f)
                repeat(3) { line(11.5f + it * 1.2f, 10.4f + it * .5f, 13.4f + it * .6f, 10.4f + it * .5f, palette.cream, .7f) }
                face(11.5f, 15.4f, .45f)
            }
            "expense:digital" -> {
                rr(5.1f, 5.7f, 13.8f, 10.3f, radius = 1.8f)
                rr(7f, 7.5f, 10f, 6.3f, palette.cream, 1.1f)
                line(3.9f, 18.2f, 20.1f, 18.2f, palette.ink, 1.6f)
                face(12f, 11.2f, .55f)
            }
            "expense:digital_accessory" -> {
                arc(palette.main, 180f, 180f, 5.2f, 4.5f, 13.6f, 13.6f, 2.1f)
                rr(4.2f, 11.2f, 4.6f, 7.1f, radius = 2f)
                rr(15.2f, 11.2f, 4.6f, 7.1f, radius = 2f)
                circle(7f, 14.4f, .45f, palette.cream)
                circle(17f, 14.4f, .45f, palette.cream)
            }
            "expense:appliance" -> {
                rr(7.1f, 4.1f, 9.8f, 15.8f, palette.main, 2f)
                line(7.4f, 10f, 16.6f, 10f, palette.cream, 1f)
                line(14.4f, 6.2f, 14.4f, 8.5f, palette.ink, 1f)
                line(14.4f, 12.1f, 14.4f, 14.5f, palette.ink, 1f)
                face(11.3f, 16.5f, .52f)
            }
            "expense:furniture" -> {
                rr(7f, 6f, 9.3f, 7.8f, radius = 2f)
                rr(5.4f, 12.2f, 12.8f, 3.4f, palette.accent, 1.3f)
                line(7f, 15.4f, 6.2f, 19.2f, palette.ink, 1.15f)
                line(16.7f, 15.4f, 17.5f, 19.2f, palette.ink, 1.15f)
                face(11.7f, 10.3f, .55f)
            }
            "expense:tools" -> {
                rotate(-35f, point(10f, 12f)) { rr(8.8f, 5f, 2.4f, 14f, palette.main, 1.2f); rr(7.2f, 4.2f, 5.6f, 3.2f, palette.accent, 1.2f) }
                rotate(35f, point(14f, 12f)) { rr(12.8f, 5f, 2.4f, 14f, palette.ink, 1.2f); circle(14f, 5.2f, 2.3f, palette.cream, true) }
                face(12f, 16.2f, .45f)
            }
            "expense:kitchenware" -> {
                circle(10f, 12.5f, 5.2f, palette.main)
                circle(10f, 12.5f, 3.7f, palette.cream)
                line(14.5f, 9.9f, 20f, 6.9f, palette.ink, 1.8f)
                circle(9f, 12.1f, .45f, palette.ink)
                circle(11f, 12.1f, .45f, palette.ink)
                face(10f, 13f, .55f)
            }
            "expense:tableware" -> {
                circle(12f, 12f, 6.2f, palette.main)
                circle(12f, 12f, 4.4f, palette.cream)
                line(4.2f, 6f, 4.2f, 18f, palette.ink, 1f)
                repeat(3) { line(3.2f + it, 5f, 3.2f + it, 8f, palette.ink, .6f) }
                face(12f, 13f, .55f)
            }
            "expense:consumables" -> {
                rr(5.2f, 8f, 13.6f, 8.5f, radius = 2f)
                rr(7.5f, 4.6f, 9f, 5f, palette.cream, 1.2f)
                rr(7.2f, 14.2f, 9.6f, 5.1f, palette.accent, 1.2f)
                line(9f, 16.2f, 15f, 16.2f, palette.cream, .8f)
                face(12f, 11.9f, .5f)
            }
            "expense:stationery" -> {
                rotate(-42f, point(12f, 12f)) {
                    rr(10f, 4f, 4f, 14.5f, radius = 1.2f)
                    val tip = Path().apply { moveTo(point(10f, 18.2f).x, point(10f, 18.2f).y); lineTo(point(14f, 18.2f).x, point(14f, 18.2f).y); lineTo(point(12f, 21f).x, point(12f, 21f).y); close() }
                    drawPath(tip, palette.accent)
                    line(10.5f, 7f, 13.5f, 7f, palette.cream, .8f)
                }
                face(11f, 11f, .45f)
            }
            "expense:tissue" -> {
                rr(5.3f, 8.2f, 13.4f, 9.5f, radius = 2.8f)
                val sheet = Path().apply { moveTo(point(9f, 8.5f).x, point(9f, 8.5f).y); lineTo(point(10.2f, 3.9f).x, point(10.2f, 3.9f).y); lineTo(point(15.6f, 5.3f).x, point(15.6f, 5.3f).y); lineTo(point(15f, 10f).x, point(15f, 10f).y); close() }
                drawPath(sheet, palette.cream)
                face(12f, 14f, .65f)
            }
            "expense:mobile" -> {
                rr(7.2f, 3.9f, 9.6f, 16.2f, radius = 2.5f)
                rr(8.6f, 6.1f, 6.8f, 9.9f, palette.cream, 1f)
                circle(12f, 18f, .65f, palette.accent)
                face(12f, 11.8f, .5f)
            }
            "expense:membership" -> {
                rr(4.4f, 7.4f, 15.2f, 9.8f, radius = 2.4f)
                repeat(4) { circle(8f + it * 2.7f, 12.3f, .8f, if (it == 1) palette.accent else palette.cream) }
                sparkle(16.8f, 8.5f, 1.2f)
                face(10.7f, 14.5f, .45f)
            }
            "expense:transport" -> {
                rr(5f, 5.2f, 14f, 12.8f, radius = 2.8f)
                rr(7f, 7f, 10f, 4.5f, palette.cream, 1.1f)
                circle(8.2f, 18.2f, 1.6f, palette.ink)
                circle(15.8f, 18.2f, 1.6f, palette.ink)
                face(12f, 14.2f, .55f)
            }
            "expense:express" -> {
                rr(5.1f, 6.7f, 13.8f, 12.2f, radius = 2.2f)
                line(5.8f, 10.2f, 18.2f, 10.2f, palette.cream, 1f)
                line(12f, 7.2f, 12f, 18.2f, palette.cream, 1f)
                line(7.2f, 5.2f, 16.8f, 5.2f, palette.accent, 1.2f)
                face(14.9f, 15f, .45f)
            }
            "expense:junk_food" -> {
                rr(5.1f, 5.2f, 13.8f, 14.3f, palette.main, 2.5f)
                rr(6.5f, 6.6f, 11f, 3f, palette.accent, 1.1f)
                repeat(3) { index ->
                    rotate(-12f + index * 12f, point(9f + index * 3f, 14f)) {
                        rr(8.1f + index * 3f, 10.5f, 1.8f, 6.8f, if (index == 1) palette.cream else palette.accent, .9f)
                    }
                }
                face(12f, 17.5f, .45f)
            }
            "expense:daily" -> {
                rr(7.2f, 8f, 9.6f, 10.8f, radius = 3f)
                rr(9.1f, 4.7f, 5.8f, 4.6f, palette.accent, 1.5f)
                line(12f, 4.7f, 12f, 3.2f, palette.ink, 1f)
                face(12f, 14.2f, .65f)
            }
            "expense:skincare" -> {
                rr(6f, 10.2f, 12f, 8.2f, radius = 3f)
                rr(7.3f, 7.3f, 9.4f, 3.6f, palette.accent, 1.2f)
                circle(7f, 6f, 1.2f, palette.cream)
                circle(16.7f, 4.8f, 1.8f, palette.main)
                circle(19f, 8f, .9f, palette.accent)
                face(12f, 14.7f, .62f)
            }
            "expense:makeup" -> {
                rr(7.3f, 8.2f, 9.4f, 10.8f, radius = 2.5f)
                rr(8.4f, 5.4f, 7.2f, 3.6f, palette.accent, 1.1f)
                rr(10f, 3.6f, 4f, 2.5f, palette.cream, 1f)
                line(9f, 11f, 15f, 11f, palette.cream, .9f)
                face(12f, 15f, .62f)
            }
            "expense:haircut" -> {
                circle(8f, 16.5f, 2.5f, palette.main, true)
                circle(16f, 16.5f, 2.5f, palette.main, true)
                line(9.8f, 14.7f, 17.8f, 6f, palette.ink, 1.2f)
                line(14.2f, 14.7f, 6.2f, 6f, palette.ink, 1.2f)
                circle(12f, 12f, .8f, palette.accent)
                face(12f, 8.3f, .48f)
            }
            "expense:lottery" -> {
                rr(4.8f, 7f, 14.4f, 10.2f, radius = 2.2f)
                repeat(3) { circle(8.2f + it * 3.8f, 12f, 1.25f, if (it == 1) palette.accent else palette.cream) }
                sparkle(17.4f, 6f, 1.3f)
                face(12f, 15.4f, .42f)
            }
            "expense:vpn" -> {
                val shield = Path().apply { moveTo(point(12f, 4f).x, point(12f, 4f).y); lineTo(point(18f, 6.5f).x, point(18f, 6.5f).y); lineTo(point(17f, 14f).x, point(17f, 14f).y); lineTo(point(12f, 19.5f).x, point(12f, 19.5f).y); lineTo(point(7f, 14f).x, point(7f, 14f).y); lineTo(point(6f, 6.5f).x, point(6f, 6.5f).y); close() }
                drawPath(shield, palette.main)
                arc(palette.cream, 200f, 140f, 8.5f, 8f, 7f, 6f, 1.1f)
                circle(9.4f, 11f, .7f, palette.accent)
                circle(14.6f, 11f, .7f, palette.accent)
                face(12f, 13.6f, .55f)
            }
            "expense:shower" -> {
                arc(palette.main, 190f, 150f, 5.8f, 5f, 10f, 8f, 2f)
                rr(13.4f, 7f, 5.1f, 3.4f, palette.accent, 1.7f)
                listOf(14f to 13f, 17f to 13.8f, 11.7f to 15.2f, 15f to 17f).forEach { (x, y) -> oval(x, y, 1.5f, 2.4f, palette.main) }
                face(9f, 10f, .42f)
            }
            "expense:laundry" -> {
                rr(5.1f, 9.2f, 13.8f, 9.6f, radius = 2.8f)
                repeat(4) { index ->
                    val x = 8f + (index % 2) * 5f
                    val y = 9f + (index / 2) * 3f
                    arc(if (index % 2 == 0) palette.accent else palette.cream, 200f, 170f, x - 2f, y - 2f, 4f, 4f, 1.6f)
                }
                line(6f, 9f, 18f, 9f, palette.ink, 1.1f)
                face(12f, 16.2f, .48f)
            }
            "expense:fitness" -> {
                line(5f, 12f, 19f, 12f, palette.ink, 1.8f)
                rr(4.5f, 8f, 3f, 8f, radius = 1.3f)
                rr(16.5f, 8f, 3f, 8f, radius = 1.3f)
                rr(7.5f, 9.5f, 2f, 5f, palette.accent, 1f)
                rr(14.5f, 9.5f, 2f, 5f, palette.accent, 1f)
                face(12f, 13.2f, .52f)
            }
            "expense:fun" -> {
                rr(5f, 8f, 14f, 9.5f, radius = 4.4f)
                circle(8.8f, 12.7f, 1.2f, palette.cream)
                line(8.8f, 10.8f, 8.8f, 14.6f, palette.cream, .8f)
                line(6.9f, 12.7f, 10.7f, 12.7f, palette.cream, .8f)
                circle(15.5f, 11.4f, .8f, palette.accent)
                circle(17f, 13.6f, .8f, palette.accent)
                face(13f, 15.5f, .42f)
            }
            "expense:travel" -> {
                rr(6f, 7f, 12f, 12f, radius = 2.8f)
                arc(palette.ink, 180f, 180f, 9f, 3.5f, 6f, 7f)
                line(9f, 8.2f, 9f, 17.5f, palette.cream, .9f)
                line(15f, 8.2f, 15f, 17.5f, palette.cream, .9f)
                face(12f, 14f, .55f)
            }
            "expense:medical" -> {
                rr(5f, 7.2f, 14f, 11.5f, radius = 3f)
                rr(9.7f, 4.7f, 4.6f, 4f, palette.accent, 1.2f)
                rr(10.6f, 9.2f, 2.8f, 7.5f, palette.cream, 1f)
                rr(8.3f, 11.5f, 7.4f, 2.8f, palette.cream, 1f)
                face(12f, 16.8f, .42f)
            }
            "expense:health_supplement" -> {
                rr(7f, 7.5f, 10f, 11.2f, radius = 2.7f)
                rr(8.3f, 4.8f, 7.4f, 3.5f, palette.accent, 1.2f)
                leaf(12f, 11.7f, -38f, palette.cream)
                leaf(13.6f, 13f, 38f, palette.cream)
                face(12f, 16.3f, .48f)
            }
            "expense:r18" -> {
                val heart = Path().apply { moveTo(point(12f, 18.5f).x, point(12f, 18.5f).y); cubicTo(point(4.5f, 13f).x, point(4.5f, 13f).y, point(6f, 6f).x, point(6f, 6f).y, point(12f, 9.3f).x, point(12f, 9.3f).y); cubicTo(point(18f, 6f).x, point(18f, 6f).y, point(19.5f, 13f).x, point(19.5f, 13f).y, point(12f, 18.5f).x, point(12f, 18.5f).y); close() }
                drawPath(heart, palette.main)
                arc(palette.accent, 180f, 180f, 9f, 3.5f, 6f, 8f, 1.4f)
                rr(8.2f, 7.7f, 7.6f, 5.6f, palette.accent, 1.8f)
                circle(12f, 10f, .65f, palette.cream)
                face(12f, 14.2f, .5f)
            }
            "expense:study" -> {
                val leftPage = Path().apply { moveTo(point(4.8f, 6.5f).x, point(4.8f, 6.5f).y); lineTo(point(11.6f, 8.4f).x, point(11.6f, 8.4f).y); lineTo(point(11.6f, 19f).x, point(11.6f, 19f).y); lineTo(point(4.8f, 17f).x, point(4.8f, 17f).y); close() }
                val rightPage = Path().apply { moveTo(point(19.2f, 6.5f).x, point(19.2f, 6.5f).y); lineTo(point(12.4f, 8.4f).x, point(12.4f, 8.4f).y); lineTo(point(12.4f, 19f).x, point(12.4f, 19f).y); lineTo(point(19.2f, 17f).x, point(19.2f, 17f).y); close() }
                drawPath(leftPage, palette.main); drawPath(rightPage, palette.accent)
                line(7f, 10.2f, 10f, 11f, palette.cream, .8f)
                line(17f, 10.2f, 14f, 11f, palette.cream, .8f)
                face(12f, 16f, .42f)
            }
            "expense:exam_registration" -> {
                rr(6f, 5f, 12f, 14.5f, radius = 2.2f)
                rr(9f, 3.7f, 6f, 3.1f, palette.accent, 1.2f)
                circle(9f, 11f, 1.2f, palette.cream, true)
                line(8.4f, 11f, 8.9f, 11.6f, palette.accent, .8f)
                line(8.9f, 11.6f, 10f, 10.1f, palette.accent, .8f)
                line(12f, 10.5f, 16f, 10.5f, palette.cream, .8f)
                line(8f, 15f, 16f, 15f, palette.cream, .8f)
                face(12f, 17.2f, .42f)
            }
            "expense:housing" -> {
                val roof = Path().apply { moveTo(point(3.8f, 11f).x, point(3.8f, 11f).y); lineTo(point(12f, 4.2f).x, point(12f, 4.2f).y); lineTo(point(20.2f, 11f).x, point(20.2f, 11f).y); close() }
                drawPath(roof, palette.accent)
                rr(6f, 10f, 12f, 9.3f, radius = 1.8f)
                rr(10.1f, 13f, 3.8f, 6.3f, palette.cream, 1f)
                face(12f, 11.8f, .45f)
            }
            "expense:utilities" -> {
                val drop = Path().apply { moveTo(point(8f, 4.5f).x, point(8f, 4.5f).y); cubicTo(point(3.7f, 10f).x, point(3.7f, 10f).y, point(4.2f, 15f).x, point(4.2f, 15f).y, point(8f, 16.2f).x, point(8f, 16.2f).y); cubicTo(point(11.8f, 15f).x, point(11.8f, 15f).y, point(12.3f, 10f).x, point(12.3f, 10f).y, point(8f, 4.5f).x, point(8f, 4.5f).y); close() }
                drawPath(drop, palette.main)
                val flame = Path().apply { moveTo(point(16f, 19f).x, point(16f, 19f).y); cubicTo(point(11.5f, 15f).x, point(11.5f, 15f).y, point(15f, 10.7f).x, point(15f, 10.7f).y, point(17.5f, 6f).x, point(17.5f, 6f).y); cubicTo(point(22f, 12f).x, point(22f, 12f).y, point(20.5f, 17.5f).x, point(20.5f, 17.5f).y, point(16f, 19f).x, point(16f, 19f).y); close() }
                drawPath(flame, palette.accent)
                face(8f, 12.3f, .45f)
            }
            "expense:transaction_fee" -> {
                rr(6f, 4.7f, 10f, 14.7f, palette.cream, 1.8f)
                repeat(3) { line(8f, 8f + it * 3f, 14f, 8f + it * 3f, palette.main, .8f) }
                circle(16.7f, 15.8f, 3.6f, palette.accent)
                circle(16.7f, 15.8f, 2.2f, palette.cream)
                line(16.7f, 14.1f, 16.7f, 17.5f, palette.ink, .75f)
                face(10.7f, 17.4f, .38f)
            }
            "expense:agency_fee" -> {
                rr(4.5f, 10.2f, 7.3f, 5f, radius = 2.5f)
                rr(12.2f, 10.2f, 7.3f, 5f, palette.accent, 2.5f)
                circle(12f, 12.7f, 2.4f, palette.cream)
                line(9.2f, 16f, 14.8f, 16f, palette.ink, 1f)
                val roof = Path().apply { moveTo(point(8f, 8f).x, point(8f, 8f).y); lineTo(point(12f, 4.7f).x, point(12f, 4.7f).y); lineTo(point(16f, 8f).x, point(16f, 8f).y); close() }
                drawPath(roof, palette.main)
                face(12f, 13f, .4f)
            }
            "expense:token" -> {
                circle(12f, 12f, 7f, palette.main)
                circle(12f, 12f, 5.3f, palette.cream)
                line(9f, 9f, 7.5f, 12f, palette.accent, 1.1f)
                line(7.5f, 12f, 9f, 15f, palette.accent, 1.1f)
                line(15f, 9f, 16.5f, 12f, palette.accent, 1.1f)
                line(16.5f, 12f, 15f, 15f, palette.accent, 1.1f)
                face(12f, 13f, .5f)
            }
            "expense:red_packet" -> {
                rr(5.5f, 5f, 13f, 14f, radius = 2.5f)
                val flap = Path().apply { moveTo(point(5.8f, 7f).x, point(5.8f, 7f).y); lineTo(point(12f, 12f).x, point(12f, 12f).y); lineTo(point(18.2f, 7f).x, point(18.2f, 7f).y); close() }
                drawPath(flap, palette.accent)
                circle(12f, 12f, 1.7f, palette.cream)
                face(12f, 16.2f, .5f)
            }
            "expense:income", "income:income" -> {
                line(12f, 19f, 12f, 10f, palette.ink, 1.2f)
                leaf(9.5f, 10.2f, 35f, palette.main)
                leaf(14.5f, 8.8f, -35f, palette.accent)
                arc(palette.main, 180f, 180f, 7f, 13f, 10f, 7f, 1.4f)
                face(12f, 17.2f, .48f)
            }
            "income:salary" -> {
                rr(5f, 8f, 14f, 10.8f, radius = 2.4f)
                arc(palette.ink, 180f, 180f, 9f, 4f, 6f, 7f)
                line(5.5f, 12f, 18.5f, 12f, palette.cream, 1f)
                circle(12f, 12f, 1f, palette.accent)
                face(12f, 16f, .55f)
            }
            "income:second_hand" -> {
                val tag = Path().apply {
                    moveTo(point(5f, 9f).x, point(5f, 9f).y)
                    lineTo(point(11f, 4.5f).x, point(11f, 4.5f).y)
                    lineTo(point(19f, 12.5f).x, point(19f, 12.5f).y)
                    lineTo(point(12.5f, 19f).x, point(12.5f, 19f).y)
                    close()
                }
                drawPath(tag, palette.main)
                circle(10.7f, 8.4f, 1.45f, palette.cream)
                line(12.3f, 12.2f, 16.1f, 12.2f, palette.accent, 1.1f)
                line(12.3f, 14.8f, 15.1f, 14.8f, palette.cream, .9f)
                face(11.8f, 16.8f, .4f)
            }
            "income:tutoring" -> {
                rr(5f, 7f, 14f, 11f, radius = 2.2f)
                line(12f, 7.5f, 12f, 17.5f, palette.cream, .9f)
                line(7f, 10f, 10f, 10f, palette.cream, .75f)
                line(14f, 10f, 17f, 10f, palette.cream, .75f)
                rotate(-35f, point(18f, 6f)) { line(18f, 3f, 18f, 9f, palette.accent, 1.2f) }
                face(12f, 15f, .48f)
            }
            "income:allowance" -> {
                oval(5f, 8f, 14f, 9.5f, palette.main)
                circle(16.7f, 8.6f, 2.2f, palette.accent)
                circle(8.2f, 12f, .65f, palette.ink)
                rr(7f, 16.2f, 2.2f, 3f, palette.main, 1f)
                rr(14.8f, 16.2f, 2.2f, 3f, palette.main, 1f)
                face(12f, 13.2f, .58f)
            }
            "income:lottery" -> {
                rr(5f, 7f, 14f, 10f, radius = 2.3f)
                sparkle(9f, 11.7f, 1.7f, palette.cream)
                sparkle(15.2f, 10.3f, 1.2f, palette.accent)
                circle(15.5f, 14.2f, 1f, palette.cream)
                face(10.7f, 15.2f, .38f)
            }
            "income:scholarship" -> {
                val cap = Path().apply { moveTo(point(4f, 9f).x, point(4f, 9f).y); lineTo(point(12f, 5f).x, point(12f, 5f).y); lineTo(point(20f, 9f).x, point(20f, 9f).y); lineTo(point(12f, 13f).x, point(12f, 13f).y); close() }
                drawPath(cap, palette.main)
                rr(7f, 11f, 10f, 5.2f, palette.accent, 2f)
                line(18f, 9f, 18f, 15f, palette.ink, 1f)
                circle(18f, 16.5f, 1f, palette.cream)
                face(12f, 14f, .45f)
            }
            "income:refund" -> {
                arc(palette.main, 45f, 285f, 5f, 5f, 14f, 14f, 2f)
                val arrow = Path().apply { moveTo(point(4.4f, 8f).x, point(4.4f, 8f).y); lineTo(point(4.8f, 13f).x, point(4.8f, 13f).y); lineTo(point(8.5f, 10.2f).x, point(8.5f, 10.2f).y); close() }
                drawPath(arrow, palette.accent)
                circle(12f, 12f, 4.2f, palette.cream)
                face(12f, 13f, .55f)
            }
            "income:gift" -> {
                rr(5.5f, 5f, 13f, 14f, radius = 2.5f)
                line(5.8f, 10f, 18.2f, 10f, palette.cream, 1f)
                val heart = Path().apply { moveTo(point(12f, 16.6f).x, point(12f, 16.6f).y); cubicTo(point(7f, 13f).x, point(7f, 13f).y, point(9f, 9.8f).x, point(9f, 9.8f).y, point(12f, 12f).x, point(12f, 12f).y); cubicTo(point(15f, 9.8f).x, point(15f, 9.8f).y, point(17f, 13f).x, point(17f, 13f).y, point(12f, 16.6f).x, point(12f, 16.6f).y); close() }
                drawPath(heart, palette.accent)
                face(12f, 8f, .4f)
            }
            "income:investment" -> {
                rr(5f, 5f, 14f, 14f, palette.cream, 2.5f)
                line(7f, 16f, 10f, 12.5f, palette.main, 1.5f)
                line(10f, 12.5f, 13f, 14f, palette.main, 1.5f)
                line(13f, 14f, 17.2f, 8f, palette.accent, 1.5f)
                val arrow = Path().apply { moveTo(point(15f, 8.2f).x, point(15f, 8.2f).y); lineTo(point(18f, 6.5f).x, point(18f, 6.5f).y); lineTo(point(17.7f, 10f).x, point(17.7f, 10f).y); close() }
                drawPath(arrow, palette.accent)
                face(10f, 17f, .38f)
            }
            "income:entertainment" -> {
                circle(9f, 15.5f, 2.5f, palette.main)
                circle(16f, 13.5f, 2.5f, palette.accent)
                line(11.5f, 15.5f, 11.5f, 6f, palette.ink, 1.4f)
                line(18.5f, 13.5f, 18.5f, 4f, palette.ink, 1.4f)
                line(11.5f, 6f, 18.5f, 4f, palette.ink, 1.4f)
                face(9f, 16f, .4f)
            }
            "income:invoice_reimbursement" -> {
                val receipt = Path().apply { moveTo(point(6f, 4.5f).x, point(6f, 4.5f).y); lineTo(point(18f, 4.5f).x, point(18f, 4.5f).y); lineTo(point(18f, 19f).x, point(18f, 19f).y); lineTo(point(15.8f, 17.5f).x, point(15.8f, 17.5f).y); lineTo(point(13.6f, 19f).x, point(13.6f, 19f).y); lineTo(point(11.4f, 17.5f).x, point(11.4f, 17.5f).y); lineTo(point(9.2f, 19f).x, point(9.2f, 19f).y); lineTo(point(6f, 17f).x, point(6f, 17f).y); close() }
                drawPath(receipt, palette.cream)
                repeat(3) { line(8f, 8f + it * 2.6f, 16f, 8f + it * 2.6f, palette.main, .8f) }
                circle(15.7f, 15.8f, 2.5f, palette.accent)
                line(14.5f, 15.8f, 15.4f, 16.7f, palette.cream, .8f)
                line(15.4f, 16.7f, 17f, 14.8f, palette.cream, .8f)
                face(10f, 16.3f, .38f)
            }
            "income:other" -> {
                rr(5f, 8f, 14f, 10.5f, radius = 3f)
                arc(palette.ink, 180f, 180f, 8f, 4f, 8f, 8f, 1.25f)
                rr(6.5f, 10f, 11f, 3.2f, palette.accent, 1.2f)
                face(12f, 16f, .58f)
            }
            "note" -> {
                rr(6f, 4.5f, 12f, 15f, palette.cream, 2f)
                repeat(3) { line(8f, 8f + it * 3.1f, 16f, 8f + it * 3.1f, palette.main, .8f) }
                face(12f, 17.5f, .42f)
            }
            else -> {
                sparkle(12f, 10f, 4f, palette.main)
                sparkle(8f, 15.5f, 1.6f, palette.accent)
                sparkle(16.5f, 16f, 1.4f, palette.main)
                face(12f, 17f, .45f)
            }
        }
    }
}

internal fun cuteMarkerKey(entry: LedgerEntry): String = when (entry.type) {
    EntryType.EXPENSE -> passiveMealMarkerOf(entry)?.let { "passive-meal:$it" } ?: "expense:${entry.category}"
    EntryType.INCOME -> "income:${canonicalIncomeSource(entry.incomeSource) ?: "income"}"
    EntryType.NOTE -> "note"
}

internal fun expenseCuteMarkerKey(value: String): String = "expense:$value"

internal fun incomeCuteMarkerKey(value: String): String = "income:${canonicalIncomeSource(value)}"

private data class CutePalette(
    val background: Color,
    val main: Color,
    val accent: Color,
    val cream: Color = Color(0xFFFFF8EC),
    val ink: Color = Color(0xFF584F5B),
    val blush: Color = Color(0xFFF6A8B5)
)

private fun cutePalette(key: String): CutePalette {
    val palettes = listOf(
        CutePalette(Color(0xFFFFE9EE), Color(0xFFF58FA4), Color(0xFFFFC15C)),
        CutePalette(Color(0xFFE7F6F2), Color(0xFF69C7B2), Color(0xFFFFB66E)),
        CutePalette(Color(0xFFEAF0FF), Color(0xFF7E9DE7), Color(0xFFF2A6C2)),
        CutePalette(Color(0xFFFFF2D9), Color(0xFFE5A94E), Color(0xFF75BFAE)),
        CutePalette(Color(0xFFF1EAFE), Color(0xFFA98ADB), Color(0xFFFF9A78)),
        CutePalette(Color(0xFFE9F5FF), Color(0xFF72B6DE), Color(0xFFFFB7C5))
    )
    val index = (key.fold(0) { acc, char -> (acc * 31 + char.code) and Int.MAX_VALUE }) % palettes.size
    return palettes[index]
}

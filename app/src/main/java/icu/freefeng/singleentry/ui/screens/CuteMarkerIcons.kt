package icu.freefeng.singleentry.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.LedgerEntry
import icu.freefeng.singleentry.data.canonicalIncomeSource
import icu.freefeng.singleentry.data.canonicalMultiExpenseCategory
import icu.freefeng.singleentry.data.isMultiExpenseCategory
import icu.freefeng.singleentry.data.passiveMealMarkerOf
import icu.freefeng.singleentry.data.singleCategoryToMultiExpense

/**
 * Original code-drawn marker set. Every visible income/expense marker is made
 * from compact color blocks and rounded strokes so it stays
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
    if (expenseValue != null) {
        MultiLevelMarkerIcon(expenseValue, modifier)
        return
    }
    val palette = cutePalette(markerKey)
    val ink = categoryMarkerInk()
    Canvas(modifier) {
        val u = size.minDimension / 24f
        val dx = (size.width - size.minDimension) / 2f
        val dy = (size.height - size.minDimension) / 2f
        fun point(x: Float, y: Float) = Offset(dx + x * u, dy + y * u)
        fun extent(w: Float, h: Float) = Size(w * u, h * u)
        fun rr(x: Float, y: Float, w: Float, h: Float, color: Color = palette.main, radius: Float = 2.4f, stroke: Boolean = false) =
            drawMarkerTile(color, point(x, y), extent(w, h), CornerRadius(radius * u), ink,
                if (stroke) categoryMarkerStroke(u) else null)
        fun circle(x: Float, y: Float, r: Float, color: Color = palette.main, stroke: Boolean = false) =
            drawMarkerDisc(color, r * u, point(x, y), ink,
                if (stroke) categoryMarkerStroke(u) else null)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Color = ink, width: Float = 1.48f) {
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
        fun leaf(x: Float, y: Float, rotation: Float = -28f, color: Color = palette.accent) {
            rotate(rotation, point(x, y)) { oval(x - 1.6f, y - .75f, 3.2f, 1.5f, color) }
        }
        fun sparkle(x: Float, y: Float, r: Float = 2f, color: Color = palette.accent) {
            line(x - r, y, x + r, y, color, .9f)
            line(x, y - r, x, y + r, color, .9f)
            circle(x, y, .55f, color)
        }

        when (markerKey) {
            "income:income" -> {
                line(12f, 19f, 12f, 10f, ink, 1.2f)
                leaf(9.5f, 10.2f, 35f, palette.main)
                leaf(14.5f, 8.8f, -35f, palette.accent)
                arc(palette.main, 180f, 180f, 7f, 13f, 10f, 7f, 1.4f)
            }
            "income:salary" -> {
                rr(5f, 8f, 14f, 10.8f, radius = 2.4f)
                arc(ink, 180f, 180f, 9f, 4f, 6f, 7f)
                line(5.5f, 12f, 18.5f, 12f, palette.cream, 1f)
                circle(12f, 12f, 1f, palette.accent)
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
            }
            "income:tutoring" -> {
                rr(5f, 7f, 14f, 11f, radius = 2.2f)
                line(12f, 7.5f, 12f, 17.5f, palette.cream, .9f)
                line(7f, 10f, 10f, 10f, palette.cream, .75f)
                line(14f, 10f, 17f, 10f, palette.cream, .75f)
                rotate(-35f, point(18f, 6f)) { line(18f, 3f, 18f, 9f, palette.accent, 1.2f) }
            }
            "income:allowance" -> {
                oval(5f, 8f, 14f, 9.5f, palette.main)
                circle(16.7f, 8.6f, 2.2f, palette.accent)
                circle(8.2f, 12f, .65f, ink)
                rr(7f, 16.2f, 2.2f, 3f, palette.main, 1f)
                rr(14.8f, 16.2f, 2.2f, 3f, palette.main, 1f)
            }
            "income:lottery" -> {
                rr(5f, 7f, 14f, 10f, radius = 2.3f)
                sparkle(9f, 11.7f, 1.7f, palette.cream)
                sparkle(15.2f, 10.3f, 1.2f, palette.accent)
                circle(15.5f, 14.2f, 1f, palette.cream)
            }
            "income:scholarship" -> {
                val cap = Path().apply { moveTo(point(4f, 9f).x, point(4f, 9f).y); lineTo(point(12f, 5f).x, point(12f, 5f).y); lineTo(point(20f, 9f).x, point(20f, 9f).y); lineTo(point(12f, 13f).x, point(12f, 13f).y); close() }
                drawPath(cap, palette.main)
                rr(7f, 11f, 10f, 5.2f, palette.accent, 2f)
                line(18f, 9f, 18f, 15f, ink, 1f)
                circle(18f, 16.5f, 1f, palette.cream)
            }
            "income:refund" -> {
                arc(palette.main, 45f, 285f, 5f, 5f, 14f, 14f, 2f)
                val arrow = Path().apply { moveTo(point(4.4f, 8f).x, point(4.4f, 8f).y); lineTo(point(4.8f, 13f).x, point(4.8f, 13f).y); lineTo(point(8.5f, 10.2f).x, point(8.5f, 10.2f).y); close() }
                drawPath(arrow, palette.accent)
                circle(12f, 12f, 4.2f, palette.cream)
            }
            "income:gift" -> {
                rr(5.5f, 5f, 13f, 14f, radius = 2.5f)
                line(5.8f, 10f, 18.2f, 10f, palette.cream, 1f)
                val heart = Path().apply { moveTo(point(12f, 16.6f).x, point(12f, 16.6f).y); cubicTo(point(7f, 13f).x, point(7f, 13f).y, point(9f, 9.8f).x, point(9f, 9.8f).y, point(12f, 12f).x, point(12f, 12f).y); cubicTo(point(15f, 9.8f).x, point(15f, 9.8f).y, point(17f, 13f).x, point(17f, 13f).y, point(12f, 16.6f).x, point(12f, 16.6f).y); close() }
                drawPath(heart, palette.accent)
            }
            "income:investment" -> {
                rr(5f, 5f, 14f, 14f, palette.cream, 2.5f)
                line(7f, 16f, 10f, 12.5f, palette.main, 1.5f)
                line(10f, 12.5f, 13f, 14f, palette.main, 1.5f)
                line(13f, 14f, 17.2f, 8f, palette.accent, 1.5f)
                val arrow = Path().apply { moveTo(point(15f, 8.2f).x, point(15f, 8.2f).y); lineTo(point(18f, 6.5f).x, point(18f, 6.5f).y); lineTo(point(17.7f, 10f).x, point(17.7f, 10f).y); close() }
                drawPath(arrow, palette.accent)
            }
            "income:entertainment" -> {
                circle(9f, 15.5f, 2.5f, palette.main)
                circle(16f, 13.5f, 2.5f, palette.accent)
                line(11.5f, 15.5f, 11.5f, 6f, ink, 1.4f)
                line(18.5f, 13.5f, 18.5f, 4f, ink, 1.4f)
                line(11.5f, 6f, 18.5f, 4f, ink, 1.4f)
            }
            "income:invoice_reimbursement" -> {
                val receipt = Path().apply { moveTo(point(6f, 4.5f).x, point(6f, 4.5f).y); lineTo(point(18f, 4.5f).x, point(18f, 4.5f).y); lineTo(point(18f, 19f).x, point(18f, 19f).y); lineTo(point(15.8f, 17.5f).x, point(15.8f, 17.5f).y); lineTo(point(13.6f, 19f).x, point(13.6f, 19f).y); lineTo(point(11.4f, 17.5f).x, point(11.4f, 17.5f).y); lineTo(point(9.2f, 19f).x, point(9.2f, 19f).y); lineTo(point(6f, 17f).x, point(6f, 17f).y); close() }
                drawPath(receipt, palette.cream)
                repeat(3) { line(8f, 8f + it * 2.6f, 16f, 8f + it * 2.6f, palette.main, .8f) }
                circle(15.7f, 15.8f, 2.5f, palette.accent)
                line(14.5f, 15.8f, 15.4f, 16.7f, palette.cream, .8f)
                line(15.4f, 16.7f, 17f, 14.8f, palette.cream, .8f)
            }
            "income:other" -> {
                rr(5f, 8f, 14f, 10.5f, radius = 3f)
                arc(ink, 180f, 180f, 8f, 4f, 8f, 8f, 1.25f)
                rr(6.5f, 10f, 11f, 3.2f, palette.accent, 1.2f)
            }
            "note" -> {
                rr(6f, 4.5f, 12f, 15f, palette.cream, 2f)
                repeat(3) { line(8f, 8f + it * 3.1f, 16f, 8f + it * 3.1f, palette.main, .8f) }
            }
            else -> {
                sparkle(12f, 10f, 4f, palette.main)
                sparkle(8f, 15.5f, 1.6f, palette.accent)
                sparkle(16.5f, 16f, 1.4f, palette.main)
            }
        }
    }
}

internal fun cuteMarkerKey(entry: LedgerEntry): String = when (entry.type) {
    EntryType.EXPENSE -> passiveMealMarkerOf(entry)?.let { "passive-meal:$it" } ?: expenseCuteMarkerKey(entry.category)
    EntryType.INCOME -> "income:${canonicalIncomeSource(entry.incomeSource) ?: "income"}"
    EntryType.NOTE -> "note"
}

internal fun expenseCuteMarkerKey(value: String): String {
    val category = if (isMultiExpenseCategory(value)) canonicalMultiExpenseCategory(value)
    else singleCategoryToMultiExpense(value)
    return "expense:$category"
}

internal fun incomeCuteMarkerKey(value: String): String = "income:${canonicalIncomeSource(value)}"

private data class CutePalette(
    val main: Color,
    val accent: Color,
    val cream: Color = Color(0xFFFFF8EC)
)

private fun cutePalette(key: String): CutePalette {
    val palettes = listOf(
        CutePalette(Color(0xFFE69AA5), Color(0xFFFFC15C)),
        CutePalette(Color(0xFF82C7B4), Color(0xFFF3B782)),
        CutePalette(Color(0xFF90A9DB), Color(0xFFEFA9B8)),
        CutePalette(Color(0xFFE5B266), Color(0xFF9FC2AA)),
        CutePalette(Color(0xFFB79CD9), Color(0xFFECAB91)),
        CutePalette(Color(0xFF8ABEDC), Color(0xFFEDB4C4))
    )
    val index = (key.fold(0) { acc, char -> (acc * 31 + char.code) and Int.MAX_VALUE }) % palettes.size
    return palettes[index]
}

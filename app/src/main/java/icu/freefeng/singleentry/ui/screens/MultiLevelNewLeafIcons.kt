package icu.freefeng.singleentry.ui.screens

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import icu.freefeng.singleentry.data.MultiExpenseItem
import icu.freefeng.singleentry.data.canonicalMultiExpenseCategory

private val newLeafIcons = mapOf(
    "multi:subscriptions:图书订阅" to "subscription_book",
    "multi:subscriptions:域名" to "subscription_domain",
    "multi:groceries:雪花酥" to "grocery_snow_nougat",
    "multi:groceries:肉纸" to "grocery_meat_paper",
    "multi:home_daily:香薰" to "home_diffuser",
    "multi:home_daily:除螨喷雾" to "home_mite_spray",
    "multi:meals:馒头" to "mantou",
    "multi:meals:大馍" to "large_steamed_bun",
    "multi:digital:手机支架" to "digital_phone_stand",
    "multi:digital:手机底座" to "digital_phone_dock",
    "multi:study:黑板" to "study_chalkboard",
    "multi:study:黑板擦" to "study_board_eraser",
    "multi:study:粉笔" to "study_chalk",
    "multi:study:知识清单" to "study_knowledge_list",
    "multi:study:知识图谱" to "study_knowledge_graph",
    "multi:travel:地图" to "travel_folded_map"
)

internal val latestLeafIconKinds: Set<String> = newLeafIcons.values.toSet()

internal fun latestLeafIconKind(item: MultiExpenseItem): String? =
    newLeafIcons[canonicalMultiExpenseCategory(item.id)]

internal fun DrawScope.drawLatestLeafIcon(kind: String, accent: Color, ink: Color) {
    val tint = when (kind) {
        "grocery_snow_nougat", "mantou", "large_steamed_bun" -> Color(0xFFCA9555)
        "grocery_meat_paper" -> Color(0xFFC57563)
        "home_diffuser" -> Color(0xFFAA7FB2)
        "home_mite_spray" -> Color(0xFF659DB1)
        "study_chalkboard" -> Color(0xFF6B9B86)
        else -> accent
    }
    NewLeafPainter(this, tint, ink).draw(kind)
}

private class NewLeafPainter(
    private val scope: DrawScope,
    private val accent: Color,
    private val ink: Color
) {
    private val u = scope.size.minDimension / 24f
    private val xOffset = (scope.size.width - scope.size.minDimension) / 2f
    private val yOffset = (scope.size.height - scope.size.minDimension) / 2f
    private val light = accent.copy(alpha = .23f)
    private val strong = accent.copy(alpha = .64f)
    private val outline = Stroke(width = 1.45f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)

    private fun at(x: Float, y: Float) = Offset(xOffset + x * u, yOffset + y * u)

    private fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Color = ink, weight: Float = 1.45f) =
        scope.drawLine(color, at(x1, y1), at(x2, y2), weight * u, StrokeCap.Round)

    private fun box(x: Float, y: Float, width: Float, height: Float, fill: Color = light, radius: Float = 1.4f) {
        val topLeft = at(x, y)
        val size = Size(width * u, height * u)
        val corner = CornerRadius(radius * u)
        scope.drawRoundRect(fill, topLeft, size, corner)
        scope.drawRoundRect(ink, topLeft, size, corner, style = outline)
    }

    private fun dot(x: Float, y: Float, radius: Float, color: Color = accent) =
        scope.drawCircle(color, radius * u, at(x, y))

    private fun ring(x: Float, y: Float, radius: Float, fill: Color = strong) {
        scope.drawCircle(fill, radius * u, at(x, y))
        scope.drawCircle(ink, radius * u, at(x, y), style = outline)
    }

    private fun form(fill: Color = light, commands: Sketch.() -> Unit) {
        val path = Sketch(xOffset, yOffset, u).apply(commands).path
        scope.drawPath(path, fill)
        scope.drawPath(path, ink, style = outline)
    }

    fun draw(kind: String) = when (kind) {
        "subscription_book" -> {
            form {
                start(4f, 5f); curve(7f, 4f, 10f, 5f, 12f, 7f)
                curve(14f, 5f, 17f, 4f, 20f, 5f)
                edge(20f, 17f); curve(17f, 16f, 14f, 17f, 12f, 19f)
                curve(10f, 17f, 7f, 16f, 4f, 17f); seal()
            }
            line(12f, 7f, 12f, 18f)
            form(strong) {
                start(15f, 5.5f); edge(18f, 5f); edge(18f, 11f)
                edge(16.5f, 10f); edge(15f, 11f); seal()
            }
        }
        "subscription_domain" -> {
            box(3.5f, 4.5f, 17f, 15f)
            line(4f, 8.5f, 20f, 8.5f)
            dot(6.5f, 6.5f, .65f)
            dot(8.6f, 6.5f, .65f)
            ring(12f, 14f, 3.1f, Color.Transparent)
            line(9.3f, 14f, 14.7f, 14f, accent, 1.3f)
            line(12f, 11.2f, 12f, 16.8f, accent, 1.3f)
        }
        "grocery_snow_nougat" -> {
            box(5.5f, 5f, 13f, 13f, light, 2.6f)
            line(6.5f, 15.7f, 17.5f, 15.7f)
            dot(9f, 9f, 1.15f)
            dot(14.4f, 11.8f, 1.15f)
            dot(10.7f, 13.4f, .65f, ink)
            line(18f, 5f, 21f, 5f, accent)
            line(19.5f, 3.5f, 19.5f, 6.5f, accent)
        }
        "grocery_meat_paper" -> {
            form {
                start(3.8f, 14.5f); edge(14.8f, 9f); edge(20.2f, 12f); edge(20.2f, 14.5f)
                edge(9.3f, 20f); edge(3.8f, 17f); seal()
            }
            form(strong) {
                start(4f, 9.5f); curve(7.2f, 8.4f, 10.2f, 6f, 15.4f, 4.8f)
                edge(20.2f, 8f); curve(16.2f, 9.2f, 12.8f, 12f, 9f, 13.2f)
                edge(4f, 11.3f); seal()
            }
            line(8f, 10.1f, 15.8f, 6.6f, ink, 1.15f)
        }
        "home_diffuser" -> {
            line(10.5f, 10f, 7.8f, 4f)
            line(12f, 10f, 12.4f, 3.8f)
            line(13.5f, 10f, 16.8f, 4.5f)
            box(7f, 9.8f, 10f, 10.4f, light, 2.4f)
            line(9.2f, 15f, 14.8f, 15f, accent, 1.7f)
        }
        "home_mite_spray" -> {
            form {
                start(8.2f, 9f); edge(12.7f, 9f); edge(15.2f, 13.2f)
                edge(15.2f, 19f); curve(15.2f, 19.9f, 14.5f, 20.3f, 13.6f, 20.3f)
                edge(7.5f, 20.3f); curve(6.5f, 20.3f, 6f, 19.9f, 6f, 19f)
                edge(6f, 14.4f); edge(8.2f, 9f); seal()
            }
            box(8f, 5.5f, 7.7f, 3.8f, strong, .7f)
            line(12.7f, 9.5f, 15f, 11f)
            line(8.4f, 16f, 12.8f, 16f, accent, 1.8f)
            dot(18.4f, 5.3f, .75f)
            dot(20.7f, 7.2f, .75f)
            dot(18.8f, 9f, .65f)
        }
        "mantou", "large_steamed_bun" -> drawSteamedBun(kind == "large_steamed_bun")
        "digital_phone_stand" -> {
            form {
                start(11.7f, 12f); edge(15.8f, 19.2f); edge(7.7f, 19.2f)
                edge(9.8f, 16.1f); seal()
            }
            form(strong) {
                start(7.2f, 4f); edge(13.5f, 4f); edge(16.4f, 14.5f); edge(9.7f, 14.5f); seal()
            }
            line(9f, 12.4f, 15.5f, 12.4f, ink, 1.1f)
            line(6f, 20f, 18.5f, 20f)
        }
        "digital_phone_dock" -> {
            box(8f, 3.8f, 8f, 12.6f)
            line(10.5f, 6.2f, 13.5f, 6.2f, accent)
            box(4.7f, 15.3f, 14.6f, 4.7f, strong, 1.6f)
            dot(12f, 17.6f, .7f, ink)
        }
        "study_chalkboard" -> {
            box(3.5f, 4.5f, 17f, 12.6f, strong, .9f)
            line(8f, 17.4f, 6f, 20.3f)
            line(16f, 17.4f, 18f, 20.3f)
            line(6.2f, 13f, 16f, 13f, ink, 1.1f)
            line(7f, 9f, 12.9f, 9f, ink, 1.1f)
        }
        "study_board_eraser" -> {
            box(5f, 11.2f, 14f, 5.1f, strong, 1.3f)
            form {
                start(5.5f, 11.2f); edge(8.6f, 6.5f); edge(16.2f, 6.5f)
                edge(18.5f, 11.2f); seal()
            }
            line(6.5f, 14.2f, 17.5f, 14.2f, ink, 1.1f)
            dot(8f, 19f, .7f)
            dot(11.5f, 20f, .55f)
        }
        "study_chalk" -> {
            form(strong) {
                start(5f, 15.8f); edge(14.5f, 6.5f); edge(17.9f, 10f)
                edge(8.6f, 19.5f); edge(5f, 18.6f); seal()
            }
            line(13f, 8.2f, 16.4f, 11.6f, ink, 1.2f)
            line(12f, 18.8f, 19f, 18.8f, accent, 1.6f)
        }
        "study_knowledge_list" -> {
            box(6.2f, 4.8f, 11.6f, 15.4f)
            box(9.3f, 4f, 5.4f, 3.2f, strong, .9f)
            listOf(10f, 13.6f, 17.1f).forEach { y ->
                line(8.6f, y, 9.5f, y + .9f, accent, 1.25f)
                line(9.5f, y + .9f, 11f, y - .6f, accent, 1.25f)
                line(12.6f, y + .3f, 15.6f, y + .3f, ink, 1.25f)
            }
        }
        "study_knowledge_graph" -> {
            line(11.9f, 12f, 5.5f, 6.3f)
            line(11.9f, 12f, 18.7f, 6.8f)
            line(11.9f, 12f, 7.4f, 18.5f)
            line(11.9f, 12f, 18.2f, 17.9f)
            ring(11.9f, 12f, 2.8f)
            ring(5.5f, 6.3f, 1.7f, light)
            ring(18.7f, 6.8f, 1.7f, light)
            ring(7.4f, 18.5f, 1.7f, light)
            ring(18.2f, 17.9f, 1.7f, light)
        }
        "travel_folded_map" -> {
            form {
                start(3.8f, 8f); edge(9.2f, 5.2f); edge(14.7f, 8f); edge(20.2f, 5.2f)
                edge(20.2f, 17f); edge(14.7f, 19.8f); edge(9.2f, 17f); edge(3.8f, 19.8f); seal()
            }
            line(9.2f, 5.6f, 9.2f, 16.7f)
            line(14.7f, 8.3f, 14.7f, 19.4f)
            dot(6.2f, 12.2f, 1.2f)
            dot(12f, 13.4f, 1.2f)
            dot(17.5f, 11.2f, 1.2f)
        }
        else -> Unit
    }

    private fun drawSteamedBun(large: Boolean) {
        form(if (large) strong else light) {
            if (large) {
                start(4f, 14f); curve(4f, 8.5f, 7.1f, 6.8f, 9.5f, 6.4f)
                edge(14.5f, 6.4f); curve(17.4f, 6.8f, 20f, 8.5f, 20f, 14f)
                curve(20f, 17.3f, 17.5f, 18.6f, 14.5f, 18.6f)
                edge(9.5f, 18.6f); curve(6.5f, 18.6f, 4f, 17.3f, 4f, 14f); seal()
            } else {
                start(4.6f, 14.3f); curve(4.6f, 10f, 8.4f, 6.7f, 12f, 6.7f)
                curve(15.6f, 6.7f, 19.4f, 10f, 19.4f, 14.3f)
                curve(19.4f, 17.7f, 16f, 18.7f, 12f, 18.7f)
                curve(8f, 18.7f, 4.6f, 17.7f, 4.6f, 14.3f); seal()
            }
        }
        if (large) {
            line(7f, 14.7f, 17f, 14.7f, ink, 1.1f)
            line(9f, 9.3f, 15f, 9.3f, ink, 1.1f)
        } else {
            line(8f, 14.4f, 16f, 14.4f, accent, 1.55f)
        }
    }
}

private class Sketch(private val x: Float, private val y: Float, private val unit: Float) {
    val path = Path()
    fun start(a: Float, b: Float) = path.moveTo(x + a * unit, y + b * unit)
    fun edge(a: Float, b: Float) = path.lineTo(x + a * unit, y + b * unit)
    fun curve(a: Float, b: Float, c: Float, d: Float, e: Float, f: Float) =
        path.cubicTo(x + a * unit, y + b * unit, x + c * unit, y + d * unit, x + e * unit, y + f * unit)
    fun seal() = path.close()
}

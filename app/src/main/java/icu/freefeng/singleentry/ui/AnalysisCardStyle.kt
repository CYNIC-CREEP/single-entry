package icu.freefeng.singleentry.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

private fun analysisDarkness(colors: ColorScheme): Float =
    ((0.65f - colors.surface.luminance()) / 0.6f).coerceIn(0f, 1f)

internal fun analysisCardShadowColor(colors: ColorScheme): Color {
    val darkness = analysisDarkness(colors)
    return lerp(colors.onSurface, Color.Black, darkness).copy(alpha = 0.012f + 0.01f * darkness)
}

/** Filled, fading silhouettes, never strokes. Same layered approach as the navigation capsule. */
@Composable
internal fun Modifier.softCardShadow(shape: Shape, strength: Float = 1f): Modifier {
    val ink = analysisCardShadowColor(MaterialTheme.colorScheme)
    return drawWithCache {
        val original = shape.createOutline(size, layoutDirection, this)
        val layers = (12 downTo 1).map { step ->
            val spread = step * 0.45.dp.toPx() * strength
            val expanded = Size(size.width + spread * 2, size.height + spread * 2)
            val outline = if (original is Outline.Rounded) {
                val rect = original.roundRect
                fun CornerRadius.grow() = CornerRadius(x + spread, y + spread)
                Outline.Rounded(RoundRect(0f, 0f, expanded.width, expanded.height,
                    rect.topLeftCornerRadius.grow(), rect.topRightCornerRadius.grow(),
                    rect.bottomRightCornerRadius.grow(), rect.bottomLeftCornerRadius.grow()))
            } else shape.createOutline(expanded, layoutDirection, this)
            Triple(spread, (13 - step) / 12f, outline)
        }
        onDrawBehind {
            layers.forEach { (spread, weight, outline) ->
                translate(left = -spread, top = 2.dp.toPx() * strength - spread) {
                    drawOutline(outline, color = ink.copy(alpha = ink.alpha * weight * strength))
                }
            }
        }
    }
}

/** A pale brown balance card, with enough of the selected palette left to coordinate. */
internal fun analysisBalanceContainer(colors: ColorScheme): Color {
    if (colors.secondary.red == colors.secondary.green && colors.secondary.green == colors.secondary.blue) {
        return lerp(colors.surface, colors.secondaryContainer, 0.68f)
    }
    // Follow the already animated scheme continuously instead of switching at a luminance threshold.
    val brown = lerp(Color(0xFFD8B99C), Color(0xFF98785F), analysisDarkness(colors))
    return lerp(colors.surface, lerp(colors.secondaryContainer, brown, 0.65f), 0.55f)
}

package icu.freefeng.singleentry.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

internal const val LedgerModuleShadowStrength = 0.84f

@Composable
internal fun Modifier.ledgerModuleShadow(
    shape: Shape,
    strength: Float = LedgerModuleShadowStrength,
): Modifier = softCardShadow(shape, strength)

private fun analysisDarkness(colors: ColorScheme): Float =
    ((0.65f - colors.surface.luminance()) / 0.6f).coerceIn(0f, 1f)

internal fun analysisCardShadowColor(colors: ColorScheme): Color {
    val darkness = analysisDarkness(colors)
    return lerp(colors.onSurface, Color.Black, darkness).copy(alpha = 0.012f + 0.01f * darkness)
}

internal data class SoftCardShadowBand(val spread: Float, val offsetY: Float, val ink: Color)

internal fun Density.softCardShadowBands(ink: Color, strength: Float): List<SoftCardShadowBand> =
    (12 downTo 1).map { step ->
        SoftCardShadowBand(
            spread = step * 0.45.dp.toPx() * strength,
            offsetY = 2.dp.toPx() * strength,
            ink = ink.copy(alpha = ink.alpha * (13 - step) / 12f * strength)
        )
    }

/** Fading silhouettes drawn outside the card outline. */
@Composable
internal fun Modifier.softCardShadow(
    shape: Shape,
    strength: Float = 1f,
    opacity: () -> Float = { 1f },
): Modifier {
    val ink = analysisCardShadowColor(MaterialTheme.colorScheme)
    return drawWithCache {
        val original = shape.createOutline(size, layoutDirection, this)
        val cardPath = Path().apply { addOutline(original) }
        val layers = softCardShadowBands(ink, strength).map { band ->
            val spread = band.spread
            val expanded = Size(size.width + spread * 2, size.height + spread * 2)
            val outline = if (original is Outline.Rounded) {
                val rect = original.roundRect
                fun CornerRadius.grow() = CornerRadius(x + spread, y + spread)
                Outline.Rounded(RoundRect(0f, 0f, expanded.width, expanded.height,
                    rect.topLeftCornerRadius.grow(), rect.topRightCornerRadius.grow(),
                    rect.bottomRightCornerRadius.grow(), rect.bottomLeftCornerRadius.grow()))
            } else shape.createOutline(expanded, layoutDirection, this)
            band to outline
        }
        onDrawBehind {
            val shadowOpacity = opacity().coerceIn(0f, 1f)
            if (shadowOpacity > 0f) {
                clipPath(cardPath, ClipOp.Difference) {
                    layers.forEach { (band, outline) ->
                        translate(left = -band.spread, top = band.offsetY - band.spread) {
                            drawOutline(outline, color = band.ink.copy(alpha = band.ink.alpha * shadowOpacity))
                        }
                    }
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

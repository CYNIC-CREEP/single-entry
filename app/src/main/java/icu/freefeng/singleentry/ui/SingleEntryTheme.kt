package icu.freefeng.singleentry.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import icu.freefeng.singleentry.data.AppPreferences
import icu.freefeng.singleentry.data.DEFAULT_SIZE_PERCENT
import icu.freefeng.singleentry.data.DownloadableFontManager
import icu.freefeng.singleentry.data.MAX_SIZE_PERCENT
import icu.freefeng.singleentry.data.MIN_SIZE_PERCENT

data class ThemePaletteInfo(
    val name: String,
    val description: String,
    val primary: Color,
    val secondary: Color
)

const val GRAPHITE_THEME_PALETTE = 6

val themePalettes = listOf(
    ThemePaletteInfo("蜜桃奶油", "温暖柔软", Color(0xFFD94F62), Color(0xFFA85F73)),
    ThemePaletteInfo("青瓷薄荷", "清爽克制", Color(0xFF4F8F80), Color(0xFF86A59D)),
    ThemePaletteInfo("雾霭香芋", "安静柔和", Color(0xFF766AA6), Color(0xFFA08FAE)),
    ThemePaletteInfo("燕麦焦糖", "自然沉稳", Color(0xFF9A6B3E), Color(0xFFAA9277)),
    ThemePaletteInfo("日光蜂蜜", "清亮明快", Color(0xFFE0AA16), Color(0xFFD4C357)),
    ThemePaletteInfo("晴空浅蓝", "通透轻盈", Color(0xFF397FB8), Color(0xFF6A8FA8)),
    ThemePaletteInfo("石墨夜色", "深邃克制", Color(0xFF4D535C), Color(0xFF767D88)),
    ThemePaletteInfo("橙香琥珀", "温暖鲜明", Color(0xFFD6672D), Color(0xFFE08A4C))
)

val LocalLayoutScale = staticCompositionLocalOf { 1f }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SingleEntryTheme(
    preferences: AppPreferences,
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val palette = preferences.themePalette.coerceIn(themePalettes.indices)
    val targetColors = remember(palette, darkTheme) {
        if (darkTheme) darkScheme(palette) else lightScheme(palette)
    }
    val colors = animateColorScheme(
        target = targetColors,
        transitionKey = palette to darkTheme
    )
    // Full-page components use the background role for an opaque paint layer.
    // Keep that role transparent so every destination reveals the themed canvas
    // below; cards, dialogs and sheets continue to use their surface colors.
    val pageColors = colors.copy(background = Color.Transparent)
    // Size sliders are intentionally applied directly: while the thumb is moving the
    // preview follows it without the old three-stop snap or a trailing animation.
    val layoutScale = continuousScale(preferences.layoutSize, minimum = 0.88f, maximum = 1.14f)
    val fontScale = continuousScale(preferences.fontSize, minimum = 0.9f, maximum = 1.12f)
    val fontFamily = when (preferences.fontStyle) {
        1 -> FontFamily.Serif
        2, 3 -> DownloadableFontManager.fontFamily(context, preferences.fontStyle)
            ?: FontFamily.SansSerif
        else -> FontFamily.SansSerif
    }
    MaterialTheme(
        colorScheme = pageColors,
        typography = personalizedTypography(fontScale, fontFamily)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = colors.background,
            contentColor = colors.onBackground
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Crossfade(
                    targetState = palette,
                    animationSpec = tween(650, easing = FastOutSlowInEasing),
                    label = "theme_pattern_crossfade"
                ) { patternPalette ->
                    ThemePatternBackground(
                        palette = patternPalette,
                        darkTheme = darkTheme,
                        colors = colors
                    )
                }
                CompositionLocalProvider(
                    LocalLayoutScale provides layoutScale,
                    LocalRippleConfiguration provides null,
                    content = content
                )
            }
        }
    }
}

@Composable
private fun ThemePatternBackground(
    palette: Int,
    darkTheme: Boolean,
    colors: ColorScheme
) {
    // Alpha stays constant while the palette itself interpolates. Jumping this
    // value at the day/night boundary produced a visible one-frame pattern flash.
    val ink = colors.primary.copy(alpha = 0.11f)
    val faintInk = colors.secondary.copy(alpha = 0.078f)
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val shortSide = size.minDimension
        val fineLine = 2.dp.toPx()
        when (palette) {
            0 -> {
                // Blush: large overlapping petals drift in from three edges.
                drawCircle(ink, shortSide * 0.38f, Offset(w * 0.02f, h * 0.13f))
                drawCircle(faintInk, shortSide * 0.34f, Offset(w * 1.02f, h * 0.40f))
                drawCircle(ink.copy(alpha = ink.alpha * 0.7f), shortSide * 0.25f, Offset(w * 0.18f, h * 0.90f))
            }
            1 -> {
                // Mint: two oversized leaves with a clear diagonal direction.
                val upperLeaf = Path().apply {
                    moveTo(-w * 0.08f, h * 0.08f)
                    cubicTo(w * 0.30f, h * 0.01f, w * 0.48f, h * 0.18f, w * 0.12f, h * 0.36f)
                    cubicTo(-w * 0.02f, h * 0.30f, -w * 0.10f, h * 0.19f, -w * 0.08f, h * 0.08f)
                    close()
                }
                val lowerLeaf = Path().apply {
                    moveTo(w * 1.07f, h * 0.63f)
                    cubicTo(w * 0.66f, h * 0.62f, w * 0.58f, h * 0.86f, w * 0.94f, h * 0.98f)
                    cubicTo(w * 1.05f, h * 0.91f, w * 1.10f, h * 0.77f, w * 1.07f, h * 0.63f)
                    close()
                }
                drawPath(upperLeaf, ink)
                drawPath(lowerLeaf, faintInk)
            }
            2 -> {
                // Lavender: broad concentric halos, not a repeated dot texture.
                val top = Offset(w * 0.92f, h * 0.18f)
                drawCircle(faintInk, shortSide * 0.36f, top)
                drawCircle(ink, shortSide * 0.29f, top, style = Stroke(22.dp.toPx()))
                val bottom = Offset(w * 0.05f, h * 0.78f)
                drawCircle(ink.copy(alpha = ink.alpha * 0.72f), shortSide * 0.30f, bottom, style = Stroke(16.dp.toPx()))
            }
            3 -> {
                // Oat: calm horizontal ribbons with deliberately uneven lengths.
                val radius = CornerRadius(42.dp.toPx(), 42.dp.toPx())
                drawRoundRect(ink, Offset(-w * 0.15f, h * 0.10f), Size(w * 0.82f, h * 0.12f), radius)
                drawRoundRect(faintInk, Offset(w * 0.38f, h * 0.44f), Size(w * 0.80f, h * 0.14f), radius)
                drawRoundRect(ink.copy(alpha = ink.alpha * 0.65f), Offset(-w * 0.26f, h * 0.82f), Size(w * 0.72f, h * 0.10f), radius)
            }
            4 -> {
                // Honey: one unmistakable sunrise and a smaller reflected glow.
                val sun = Offset(w * 0.90f, h * 0.16f)
                drawCircle(ink, shortSide * 0.31f, sun)
                repeat(8) { ray ->
                    val angle = Math.toRadians((ray * 45.0)).toFloat()
                    val inner = shortSide * 0.36f
                    val outer = shortSide * 0.48f
                    drawLine(
                        faintInk,
                        Offset(sun.x + kotlin.math.cos(angle) * inner, sun.y + kotlin.math.sin(angle) * inner),
                        Offset(sun.x + kotlin.math.cos(angle) * outer, sun.y + kotlin.math.sin(angle) * outer),
                        7.dp.toPx()
                    )
                }
                drawCircle(faintInk, shortSide * 0.24f, Offset(w * 0.05f, h * 0.84f))
            }
            5 -> {
                // Sky: large cloud banks built from overlapping soft circles.
                drawCircle(ink, shortSide * 0.24f, Offset(w * 0.10f, h * 0.18f))
                drawCircle(ink, shortSide * 0.31f, Offset(w * 0.36f, h * 0.14f))
                drawCircle(faintInk, shortSide * 0.25f, Offset(w * 0.58f, h * 0.20f))
                drawCircle(faintInk, shortSide * 0.27f, Offset(w * 0.82f, h * 0.82f))
                drawCircle(ink.copy(alpha = ink.alpha * 0.62f), shortSide * 0.20f, Offset(w * 1.03f, h * 0.76f))
            }
            GRAPHITE_THEME_PALETTE -> {
                // Graphite: restrained but visible broad diagonal bands.
                var x = -h
                while (x < w) {
                    drawLine(faintInk, Offset(x, 0f), Offset(x + h, h), 34.dp.toPx())
                    x += shortSide * 0.34f
                }
            }
            else -> {
                // Amber: two large faceted diamonds anchored to opposite corners.
                fun diamond(center: Offset, radius: Float, color: Color) {
                    val path = Path().apply {
                        moveTo(center.x, center.y - radius)
                        lineTo(center.x + radius, center.y)
                        lineTo(center.x, center.y + radius)
                        lineTo(center.x - radius, center.y)
                        close()
                    }
                    drawPath(path, color)
                }
                diamond(Offset(w * 0.08f, h * 0.18f), shortSide * 0.38f, ink)
                diamond(Offset(w * 0.92f, h * 0.76f), shortSide * 0.34f, faintInk)
                diamond(Offset(w * 0.52f, h * 0.48f), shortSide * 0.12f, ink.copy(alpha = ink.alpha * 0.58f))
            }
        }
    }
}

internal fun continuousScale(percent: Float, minimum: Float, maximum: Float): Float {
    val safePercent = if (percent.isFinite()) {
        percent.coerceIn(MIN_SIZE_PERCENT, MAX_SIZE_PERCENT)
    } else {
        DEFAULT_SIZE_PERCENT
    }
    return if (safePercent <= DEFAULT_SIZE_PERCENT) {
        minimum + (1f - minimum) * (safePercent / DEFAULT_SIZE_PERCENT)
    } else {
        1f + (maximum - 1f) *
            ((safePercent - DEFAULT_SIZE_PERCENT) / (MAX_SIZE_PERCENT - DEFAULT_SIZE_PERCENT))
    }
}

@Composable
private fun animateColorScheme(
    target: ColorScheme,
    transitionKey: Pair<Int, Boolean>
): ColorScheme {
    var start by remember { mutableStateOf(target) }
    var end by remember { mutableStateOf(target) }
    var initialized by remember { mutableStateOf(false) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(transitionKey) {
        if (!initialized) {
            start = target
            end = target
            progress.snapTo(1f)
            initialized = true
            return@LaunchedEffect
        }
        // A new tap may arrive before the previous transition finishes. Start the
        // next one from the exact currently displayed scheme instead of restarting
        // from either endpoint; this is what removes the repeated bottom-bar flash.
        val current = lerpColorScheme(start, end, progress.value)
        start = current
        end = target
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(700, easing = FastOutSlowInEasing)
        )
    }
    return lerpColorScheme(start, end, progress.value)
}

private fun lerpColorScheme(start: ColorScheme, end: ColorScheme, fraction: Float): ColorScheme =
    end.copy(
        primary = lerp(start.primary, end.primary, fraction),
        onPrimary = lerp(start.onPrimary, end.onPrimary, fraction),
        primaryContainer = lerp(start.primaryContainer, end.primaryContainer, fraction),
        onPrimaryContainer = lerp(start.onPrimaryContainer, end.onPrimaryContainer, fraction),
        inversePrimary = lerp(start.inversePrimary, end.inversePrimary, fraction),
        secondary = lerp(start.secondary, end.secondary, fraction),
        onSecondary = lerp(start.onSecondary, end.onSecondary, fraction),
        secondaryContainer = lerp(start.secondaryContainer, end.secondaryContainer, fraction),
        onSecondaryContainer = lerp(start.onSecondaryContainer, end.onSecondaryContainer, fraction),
        tertiary = lerp(start.tertiary, end.tertiary, fraction),
        onTertiary = lerp(start.onTertiary, end.onTertiary, fraction),
        tertiaryContainer = lerp(start.tertiaryContainer, end.tertiaryContainer, fraction),
        onTertiaryContainer = lerp(start.onTertiaryContainer, end.onTertiaryContainer, fraction),
        background = lerp(start.background, end.background, fraction),
        onBackground = lerp(start.onBackground, end.onBackground, fraction),
        surface = lerp(start.surface, end.surface, fraction),
        onSurface = lerp(start.onSurface, end.onSurface, fraction),
        surfaceVariant = lerp(start.surfaceVariant, end.surfaceVariant, fraction),
        onSurfaceVariant = lerp(start.onSurfaceVariant, end.onSurfaceVariant, fraction),
        surfaceTint = lerp(start.surfaceTint, end.surfaceTint, fraction),
        inverseSurface = lerp(start.inverseSurface, end.inverseSurface, fraction),
        inverseOnSurface = lerp(start.inverseOnSurface, end.inverseOnSurface, fraction),
        error = lerp(start.error, end.error, fraction),
        onError = lerp(start.onError, end.onError, fraction),
        errorContainer = lerp(start.errorContainer, end.errorContainer, fraction),
        onErrorContainer = lerp(start.onErrorContainer, end.onErrorContainer, fraction),
        outline = lerp(start.outline, end.outline, fraction),
        outlineVariant = lerp(start.outlineVariant, end.outlineVariant, fraction),
        scrim = lerp(start.scrim, end.scrim, fraction),
        surfaceBright = lerp(start.surfaceBright, end.surfaceBright, fraction),
        surfaceDim = lerp(start.surfaceDim, end.surfaceDim, fraction),
        surfaceContainer = lerp(start.surfaceContainer, end.surfaceContainer, fraction),
        surfaceContainerHigh = lerp(start.surfaceContainerHigh, end.surfaceContainerHigh, fraction),
        surfaceContainerHighest = lerp(start.surfaceContainerHighest, end.surfaceContainerHighest, fraction),
        surfaceContainerLow = lerp(start.surfaceContainerLow, end.surfaceContainerLow, fraction),
        surfaceContainerLowest = lerp(start.surfaceContainerLowest, end.surfaceContainerLowest, fraction)
    )

private fun lightScheme(palette: Int) = when (palette) {
    1 -> lightColorScheme(
        primary = Color(0xFF4F8F80), onPrimary = Color.White,
        primaryContainer = Color(0xFFD5EAE3), onPrimaryContainer = Color(0xFF173A32),
        secondary = Color(0xFF66877F), onSecondary = Color.White,
        secondaryContainer = Color(0xFFE1ECE8), onSecondaryContainer = Color(0xFF243D37),
        tertiary = Color(0xFF6F8275), onTertiary = Color.White,
        tertiaryContainer = Color(0xFFE4ECE5), onTertiaryContainer = Color(0xFF26372B),
        background = Color(0xFFF6FAF8), surface = Color(0xFFFCFEFD),
        surfaceVariant = Color(0xFFE5EEEA), onBackground = Color(0xFF1B2522),
        onSurface = Color(0xFF1B2522), onSurfaceVariant = Color(0xFF52615C),
        outline = Color(0xFF71807B), outlineVariant = Color(0xFFC4D2CD)
    )
    2 -> lightColorScheme(
        primary = Color(0xFF766AA6), onPrimary = Color.White,
        primaryContainer = Color(0xFFE5E0F2), onPrimaryContainer = Color(0xFF302A51),
        secondary = Color(0xFF81758D), onSecondary = Color.White,
        secondaryContainer = Color(0xFFECE6F0), onSecondaryContainer = Color(0xFF342E3A),
        tertiary = Color(0xFF7B758E), onTertiary = Color.White,
        tertiaryContainer = Color(0xFFE9E6F0), onTertiaryContainer = Color(0xFF302C3C),
        background = Color(0xFFF9F7FC), surface = Color(0xFFFDFBFF),
        surfaceVariant = Color(0xFFEAE6EF), onBackground = Color(0xFF211F27),
        onSurface = Color(0xFF211F27), onSurfaceVariant = Color(0xFF625E68),
        outline = Color(0xFF7B7782), outlineVariant = Color(0xFFCCC7D1)
    )
    3 -> lightColorScheme(
        primary = Color(0xFF9A6B3E), onPrimary = Color.White,
        primaryContainer = Color(0xFFF0DFCE), onPrimaryContainer = Color(0xFF442C18),
        secondary = Color(0xFF7A6A58), onSecondary = Color.White,
        secondaryContainer = Color(0xFFECE3D9), onSecondaryContainer = Color(0xFF33291F),
        tertiary = Color(0xFF8B795F), onTertiary = Color.White,
        tertiaryContainer = Color(0xFFEDE5D9), onTertiaryContainer = Color(0xFF382E20),
        background = Color(0xFFFBF8F3), surface = Color(0xFFFFFCF8),
        surfaceVariant = Color(0xFFEDE7DF), onBackground = Color(0xFF28231E),
        onSurface = Color(0xFF28231E), onSurfaceVariant = Color(0xFF665E56),
        outline = Color(0xFF80776E), outlineVariant = Color(0xFFD2C8BE)
    )
    4 -> lightColorScheme(
        primary = Color(0xFFD7A20A), onPrimary = Color(0xFF302500),
        primaryContainer = Color(0xFFFFE2A1), onPrimaryContainer = Color(0xFF352100),
        secondary = Color(0xFFA28C2D), onSecondary = Color(0xFF282200),
        secondaryContainer = Color(0xFFF5E6B2), onSecondaryContainer = Color(0xFF302800),
        tertiary = Color(0xFFC88D31), onTertiary = Color(0xFF302000),
        tertiaryContainer = Color(0xFFFFDDB4), onTertiaryContainer = Color(0xFF2E1F08),
        background = Color(0xFFFFF9EE), surface = Color(0xFFFFFCF6),
        surfaceVariant = Color(0xFFF2E8D4), onBackground = Color(0xFF282116),
        onSurface = Color(0xFF282116), onSurfaceVariant = Color(0xFF665D4C),
        outline = Color(0xFF847761), outlineVariant = Color(0xFFD7C9AC)
    )
    5 -> lightColorScheme(
        primary = Color(0xFF397FB8), onPrimary = Color.White,
        primaryContainer = Color(0xFFD3E9FF), onPrimaryContainer = Color(0xFF0A3553),
        secondary = Color(0xFF6A8FA8), onSecondary = Color.White,
        secondaryContainer = Color(0xFFD9EAF4), onSecondaryContainer = Color(0xFF213C4C),
        tertiary = Color(0xFF6882A6), onTertiary = Color.White,
        tertiaryContainer = Color(0xFFDCE6FF), onTertiaryContainer = Color(0xFF223653),
        background = Color(0xFFF7FAFE), surface = Color(0xFFFBFCFF),
        surfaceVariant = Color(0xFFE2EAF2), onBackground = Color(0xFF19242D),
        onSurface = Color(0xFF19242D), onSurfaceVariant = Color(0xFF53616D),
        outline = Color(0xFF71808C), outlineVariant = Color(0xFFC2CFDA)
    )
    6 -> lightColorScheme(
        primary = Color(0xFF4D535C), onPrimary = Color.White,
        primaryContainer = Color(0xFFDDE1E7), onPrimaryContainer = Color(0xFF20242A),
        secondary = Color(0xFF6C737E), onSecondary = Color.White,
        secondaryContainer = Color(0xFFE1E4E9), onSecondaryContainer = Color(0xFF292E35),
        tertiary = Color(0xFF637080), onTertiary = Color.White,
        tertiaryContainer = Color(0xFFDCE4EE), onTertiaryContainer = Color(0xFF252F3A),
        background = Color(0xFFF6F7F9), surface = Color(0xFFFCFCFD),
        surfaceVariant = Color(0xFFE6E8EC), onBackground = Color(0xFF1C1E22),
        onSurface = Color(0xFF1C1E22), onSurfaceVariant = Color(0xFF5B6068),
        outline = Color(0xFF777C84), outlineVariant = Color(0xFFC8CBD1)
    )
    7 -> lightColorScheme(
        primary = Color(0xFFD6672D), onPrimary = Color.White,
        primaryContainer = Color(0xFFFFDCC8), onPrimaryContainer = Color(0xFF461B08),
        secondary = Color(0xFFA66B49), onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFDBCA), onSecondaryContainer = Color(0xFF3D2112),
        tertiary = Color(0xFF8D7242), onTertiary = Color.White,
        tertiaryContainer = Color(0xFFF9E2B7), onTertiaryContainer = Color(0xFF34280B),
        background = Color(0xFFFFF8F4), surface = Color(0xFFFFFBF8),
        surfaceVariant = Color(0xFFF6E4DA), onBackground = Color(0xFF2B211C),
        onSurface = Color(0xFF2B211C), onSurfaceVariant = Color(0xFF685950),
        outline = Color(0xFF8B756A), outlineVariant = Color(0xFFE0C6B8)
    )
    else -> lightColorScheme(
        primary = Color(0xFFD64A5E), onPrimary = Color.White,
        primaryContainer = Color(0xFFFFD9DE), onPrimaryContainer = Color(0xFF49131E),
        secondary = Color(0xFF9B5365), onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFD9E1), onSecondaryContainer = Color(0xFF3F1520),
        tertiary = Color(0xFFA66A55), onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFFDACD), onTertiaryContainer = Color(0xFF3C1C13),
        background = Color(0xFFFFF8F8), surface = Color(0xFFFFFBFB),
        surfaceVariant = Color(0xFFF5E3E6), onBackground = Color(0xFF2D2022),
        onSurface = Color(0xFF2D2022), onSurfaceVariant = Color(0xFF66575A),
        outline = Color(0xFF897276), outlineVariant = Color(0xFFDEC2C8)
    )
}

private fun darkScheme(palette: Int) = when (palette) {
    1 -> darkColorScheme(
        primary = Color(0xFF9BCBBE), onPrimary = Color(0xFF07372E),
        primaryContainer = Color(0xFF315E54), onPrimaryContainer = Color(0xFFD5EAE3),
        secondary = Color(0xFFAFC7C0), onSecondary = Color(0xFF203832),
        secondaryContainer = Color(0xFF455E57), onSecondaryContainer = Color(0xFFDCEAE6),
        tertiary = Color(0xFFB9C8BE), onTertiary = Color(0xFF25372C),
        tertiaryContainer = Color(0xFF3F5346), onTertiaryContainer = Color(0xFFDCE9DF),
        background = Color(0xFF121A18),
        surface = Color(0xFF19221F), surfaceVariant = Color(0xFF3B4945),
        onBackground = Color(0xFFDDE8E4), onSurface = Color(0xFFDDE8E4),
        onSurfaceVariant = Color(0xFFBECBC7), outline = Color(0xFF899A94),
        outlineVariant = Color(0xFF43534E)
    )
    2 -> darkColorScheme(
        primary = Color(0xFFC6BCE6), onPrimary = Color(0xFF302957),
        primaryContainer = Color(0xFF554C7A), onPrimaryContainer = Color(0xFFE5E0F2),
        secondary = Color(0xFFC9BECE), onSecondary = Color(0xFF342E3A),
        secondaryContainer = Color(0xFF5C5262), onSecondaryContainer = Color(0xFFECE6F0),
        tertiary = Color(0xFFC5C0D2), onTertiary = Color(0xFF302C3C),
        tertiaryContainer = Color(0xFF514C61), onTertiaryContainer = Color(0xFFE9E6F0),
        background = Color(0xFF18161C),
        surface = Color(0xFF211E25), surfaceVariant = Color(0xFF48434D),
        onBackground = Color(0xFFEAE1ED), onSurface = Color(0xFFEAE1ED),
        onSurfaceVariant = Color(0xFFCEC7D2), outline = Color(0xFF98909D),
        outlineVariant = Color(0xFF514B56)
    )
    3 -> darkColorScheme(
        primary = Color(0xFFDDB58D), onPrimary = Color(0xFF442B16),
        primaryContainer = Color(0xFF67472B), onPrimaryContainer = Color(0xFFF0DFCE),
        secondary = Color(0xFFC7B8A7), onSecondary = Color(0xFF33291F),
        secondaryContainer = Color(0xFF5A4D40), onSecondaryContainer = Color(0xFFECE3D9),
        tertiary = Color(0xFFD0BEA4), onTertiary = Color(0xFF382E20),
        tertiaryContainer = Color(0xFF5C4E39), onTertiaryContainer = Color(0xFFEDE5D9),
        background = Color(0xFF1C1814),
        surface = Color(0xFF25201B), surfaceVariant = Color(0xFF4C453D),
        onBackground = Color(0xFFEDE2D4), onSurface = Color(0xFFEDE2D4),
        onSurfaceVariant = Color(0xFFD2C7BB), outline = Color(0xFF9D9185),
        outlineVariant = Color(0xFF554D44)
    )
    4 -> darkColorScheme(
        primary = Color(0xFFFFD55C), onPrimary = Color(0xFF3B2F00),
        primaryContainer = Color(0xFF665000), onPrimaryContainer = Color(0xFFFFE6A0),
        secondary = Color(0xFFE4D477), onSecondary = Color(0xFF393100),
        secondaryContainer = Color(0xFF574B16), onSecondaryContainer = Color(0xFFF5E6B2),
        tertiary = Color(0xFFE2BE8A), onTertiary = Color(0xFF402D11),
        tertiaryContainer = Color(0xFF5A4325), onTertiaryContainer = Color(0xFFFFDDB4),
        background = Color(0xFF19150E), surface = Color(0xFF231D14),
        surfaceVariant = Color(0xFF4B4132), onBackground = Color(0xFFECE3D4),
        onSurface = Color(0xFFECE3D4), onSurfaceVariant = Color(0xFFD1C5B1),
        outline = Color(0xFF9A8D76), outlineVariant = Color(0xFF544937)
    )
    5 -> darkColorScheme(
        primary = Color(0xFFA6CEFA), onPrimary = Color(0xFF093451),
        primaryContainer = Color(0xFF244E70), onPrimaryContainer = Color(0xFFD3E9FF),
        secondary = Color(0xFFB4CCDA), onSecondary = Color(0xFF203744),
        secondaryContainer = Color(0xFF3C5462), onSecondaryContainer = Color(0xFFD9EAF4),
        tertiary = Color(0xFFB7C9ED), onTertiary = Color(0xFF263751),
        tertiaryContainer = Color(0xFF40516D), onTertiaryContainer = Color(0xFFDCE6FF),
        background = Color(0xFF101820), surface = Color(0xFF18212A),
        surfaceVariant = Color(0xFF394956), onBackground = Color(0xFFDDE7EF),
        onSurface = Color(0xFFDDE7EF), onSurfaceVariant = Color(0xFFC2CFD9),
        outline = Color(0xFF8C9BA7), outlineVariant = Color(0xFF41515E)
    )
    6 -> darkColorScheme(
        primary = Color(0xFFC6CAD2), onPrimary = Color(0xFF292E35),
        primaryContainer = Color(0xFF343A43), onPrimaryContainer = Color(0xFFE0E3E9),
        secondary = Color(0xFFBFC5CF), onSecondary = Color(0xFF29313A),
        secondaryContainer = Color(0xFF3E454F), onSecondaryContainer = Color(0xFFE1E4E9),
        tertiary = Color(0xFFB9C2CD), onTertiary = Color(0xFF25303B),
        tertiaryContainer = Color(0xFF39434F), onTertiaryContainer = Color(0xFFDCE4EE),
        background = Color(0xFF0F1115), surface = Color(0xFF171A20),
        surfaceVariant = Color(0xFF353A43), onBackground = Color(0xFFE5E7EB),
        onSurface = Color(0xFFE5E7EB), onSurfaceVariant = Color(0xFFC5CAD2),
        outline = Color(0xFF9097A2), outlineVariant = Color(0xFF444A54)
    )
    7 -> darkColorScheme(
        primary = Color(0xFFFFB692), onPrimary = Color(0xFF652704),
        primaryContainer = Color(0xFF8B3F17), onPrimaryContainer = Color(0xFFFFDCC8),
        secondary = Color(0xFFE5BEA8), onSecondary = Color(0xFF442B1E),
        secondaryContainer = Color(0xFF624331), onSecondaryContainer = Color(0xFFFFDBCA),
        tertiary = Color(0xFFDCC492), onTertiary = Color(0xFF3D2F0C),
        tertiaryContainer = Color(0xFF584719), onTertiaryContainer = Color(0xFFF9E2B7),
        background = Color(0xFF1D1410), surface = Color(0xFF281C17),
        surfaceVariant = Color(0xFF523F35), onBackground = Color(0xFFF2E0D8),
        onSurface = Color(0xFFF2E0D8), onSurfaceVariant = Color(0xFFD9C4B9),
        outline = Color(0xFFA38D81), outlineVariant = Color(0xFF5B473C)
    )
    else -> darkColorScheme(
        primary = Color(0xFFFFB2BE), onPrimary = Color(0xFF650026),
        primaryContainer = Color(0xFF8C1938), onPrimaryContainer = Color(0xFFFFD9DE),
        secondary = Color(0xFFFFB0C2), onSecondary = Color(0xFF5D102B),
        secondaryContainer = Color(0xFF7C2942), onSecondaryContainer = Color(0xFFFFD9E1),
        tertiary = Color(0xFFFFB59C), onTertiary = Color(0xFF5C180B),
        tertiaryContainer = Color(0xFF7B3B29), onTertiaryContainer = Color(0xFFFFDACD),
        background = Color(0xFF1C1215), surface = Color(0xFF26191D),
        surfaceVariant = Color(0xFF503C42), onBackground = Color(0xFFF2DEE2),
        onSurface = Color(0xFFF2DEE2), onSurfaceVariant = Color(0xFFD8C1C6),
        outline = Color(0xFFA98B92), outlineVariant = Color(0xFF59434A)
    )
}

private fun personalizedTypography(scale: Float, family: FontFamily): Typography {
    val base = Typography()
    fun TextStyle.personalized() = copy(fontFamily = family, fontSize = fontSize * scale, lineHeight = lineHeight * scale)
    return base.copy(
        displayLarge = base.displayLarge.personalized(),
        displayMedium = base.displayMedium.personalized(),
        displaySmall = base.displaySmall.personalized(),
        headlineLarge = base.headlineLarge.personalized(),
        headlineMedium = base.headlineMedium.personalized(),
        headlineSmall = base.headlineSmall.personalized(),
        titleLarge = base.titleLarge.personalized(),
        titleMedium = base.titleMedium.personalized(),
        titleSmall = base.titleSmall.personalized(),
        bodyLarge = base.bodyLarge.personalized(),
        bodyMedium = base.bodyMedium.personalized(),
        bodySmall = base.bodySmall.personalized(),
        labelLarge = base.labelLarge.personalized(),
        labelMedium = base.labelMedium.personalized(),
        labelSmall = base.labelSmall.personalized()
    )
}

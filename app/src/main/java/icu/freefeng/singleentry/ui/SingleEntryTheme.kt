package icu.freefeng.singleentry.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import icu.freefeng.singleentry.R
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
private const val WarmPaperTheme = 8

val themePalettes = mapOf(
    0 to ThemePaletteInfo("黑白", "黑白与中性灰", Color.White, Color(0xFF525252)),
    2 to ThemePaletteInfo("雾霭香芋", "安静柔和", Color(0xFF766AA6), Color(0xFFA08FAE)),
    3 to ThemePaletteInfo("燕麦焦糖", "自然沉稳", Color(0xFF9A6B3E), Color(0xFFAA9277)),
    4 to ThemePaletteInfo("日光蜂蜜", "清亮明快", Color(0xFFE0AA16), Color(0xFFD4C357)),
    5 to ThemePaletteInfo("晴空浅蓝", "通透轻盈", Color(0xFF397FB8), Color(0xFF6A8FA8)),
    GRAPHITE_THEME_PALETTE to ThemePaletteInfo("石墨夜色", "深邃克制", Color(0xFF4D535C), Color(0xFF767D88)),
    7 to ThemePaletteInfo("橙香琥珀", "温暖鲜明", Color(0xFFD6672D), Color(0xFFE08A4C)),
    WarmPaperTheme to ThemePaletteInfo("暖纸陶橘", "奶油纸面与陶土暖橘", Color(0xFF9A563E), Color(0xFF80604A))
)

internal fun availableThemePalette(storedId: Int): Int = if (storedId in themePalettes) storedId else 0

internal val DefaultLedgerFont by lazy { FontFamily(Font(R.font.xiaolai_regular)) }
internal const val MARKER_GOTHIC_STYLE = 4
internal val MarkerGothicFont by lazy { FontFamily(Font(R.font.lxgw_marker_gothic_regular)) }

// The former downloadable Xiaolai (2) and the original default (0) now share the bundled font.
internal fun availableLedgerFontStyle(storedId: Int): Int = when (storedId) {
    1, 3, MARKER_GOTHIC_STYLE -> storedId
    else -> 0
}

val LocalLayoutScale = staticCompositionLocalOf { 1f }
internal val LocalPageBackgroundColor = staticCompositionLocalOf { Color(0xFFF6F6F6) }

// Compact controls use a true pill. Panels keep a radius cap so the
// curve doesn't intrude into content as dialogs and cards get taller.
internal val LedgerControlShape = RoundedCornerShape(50)
internal val LedgerPanelCorner = 28.dp

private val LedgerShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(LedgerPanelCorner),
    extraLarge = RoundedCornerShape(34.dp)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SingleEntryTheme(
    preferences: AppPreferences,
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val captureLayer = rememberGraphicsLayer()
    val reveal = remember(captureLayer, scope) { ThemeReveal(captureLayer, scope) }
    val palette = availableThemePalette(preferences.themePalette)
    val targetColors = remember(palette, darkTheme) {
        themeColorScheme(palette, darkTheme)
    }
    val colors = animateColorScheme(
        target = targetColors,
        transitionKey = palette to darkTheme,
        revealed = reveal.isRevealing
    )
    // Overlay destinations reveal the root's animated, solid background.
    val pageColors = colors.copy(background = Color.Transparent)
    // Size sliders are intentionally applied directly: while the thumb is moving the
    // preview follows it without the old three-stop snap or a trailing animation.
    val layoutScale = continuousScale(preferences.layoutSize, minimum = 0.88f, maximum = 1.14f)
    val fontScale = continuousScale(preferences.fontSize, minimum = 0.9f, maximum = 1.12f)
    val fontFamily = when (val style = availableLedgerFontStyle(preferences.fontStyle)) {
        1 -> FontFamily.Serif
        3 -> DownloadableFontManager.fontFamily(context, style) ?: DefaultLedgerFont
        MARKER_GOTHIC_STYLE -> MarkerGothicFont
        else -> DefaultLedgerFont
    }
    MaterialTheme(
        colorScheme = pageColors,
        shapes = LedgerShapes,
        typography = personalizedTypography(fontScale, fontFamily)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize().themeReveal(reveal),
            color = colors.background,
            contentColor = colors.onBackground
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                CompositionLocalProvider(
                    LocalLayoutScale provides layoutScale,
                    LocalPageBackgroundColor provides colors.background,
                    LocalDarkTheme provides darkTheme,
                    LocalThemeReveal provides reveal,
                    LocalRippleConfiguration provides null,
                    content = content
                )
            }
        }
    }
}

internal fun themeColorScheme(palette: Int, darkTheme: Boolean): ColorScheme {
    val id = availableThemePalette(palette)
    val scheme = if (id == 0) monochromeScheme(darkTheme) else if (darkTheme) darkScheme(id) else lightScheme(id)
    val paper = if (darkTheme) scheme.background else lerp(scheme.background, scheme.onBackground, 0.012f)
    return scheme.copy(
        background = paper,
        surfaceVariant = if (darkTheme) scheme.surfaceVariant else lerp(scheme.surfaceVariant, scheme.surface, 0.18f),
        surfaceBright = if (darkTheme) lerp(scheme.surface, scheme.onSurface, 0.12f) else scheme.surface,
        surfaceDim = if (darkTheme) paper else lerp(paper, scheme.onSurface, 0.06f),
        surfaceContainerLowest = if (darkTheme) paper else scheme.surface,
        surfaceContainerLow = lerp(scheme.surface, scheme.onSurface, if (darkTheme) 0.035f else 0.018f),
        surfaceContainer = lerp(scheme.surface, scheme.onSurface, if (darkTheme) 0.064f else 0.040f),
        surfaceContainerHigh = lerp(scheme.surface, scheme.onSurface, if (darkTheme) 0.09f else 0.067f),
        surfaceContainerHighest = lerp(scheme.surface, scheme.onSurface, if (darkTheme) 0.12f else 0.095f)
    )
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
    transitionKey: Pair<Int, Boolean>,
    revealed: Boolean
): ColorScheme {
    var start by remember { mutableStateOf(target) }
    var end by remember { mutableStateOf(target) }
    var initialized by remember { mutableStateOf(false) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(transitionKey, revealed) {
        if (!initialized || revealed) {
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
        if (current == target) return@LaunchedEffect
        start = current
        end = target
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(ThemeTransitionMillis, easing = FastOutSlowInEasing)
        )
    }
    return if (revealed) target else lerpColorScheme(start, end, progress.value)
}

internal fun lerpColorScheme(start: ColorScheme, end: ColorScheme, fraction: Float): ColorScheme {
    if (fraction <= 0f) return start
    if (fraction >= 1f) return end
    val blended = end.copy(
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
    return blended.copy(
        onPrimary = readableThemeInk(blended.primary, blended.onPrimary),
        onPrimaryContainer = readableThemeInk(blended.primaryContainer, blended.onPrimaryContainer),
        onSecondary = readableThemeInk(blended.secondary, blended.onSecondary),
        onSecondaryContainer = readableThemeInk(blended.secondaryContainer, blended.onSecondaryContainer),
        onTertiary = readableThemeInk(blended.tertiary, blended.onTertiary),
        onTertiaryContainer = readableThemeInk(blended.tertiaryContainer, blended.onTertiaryContainer),
        onBackground = readableThemeInk(blended.background, blended.onBackground),
        onSurface = readableThemeInk(blended.surface, blended.onSurface),
        onSurfaceVariant = readableThemeInk(blended.surfaceVariant, blended.onSurfaceVariant),
        inverseOnSurface = readableThemeInk(blended.inverseSurface, blended.inverseOnSurface),
        onError = readableThemeInk(blended.error, blended.onError),
        onErrorContainer = readableThemeInk(blended.errorContainer, blended.onErrorContainer)
    )
}

internal fun themeContrast(first: Color, second: Color): Float {
    val a = first.luminance()
    val b = second.luminance()
    return (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
}

private fun readableThemeInk(surface: Color, preferred: Color): Color {
    if (themeContrast(surface, preferred) >= 4.5f) return preferred
    val neutralInk = if (themeContrast(surface, Color.Black) >= themeContrast(surface, Color.White)) Color.Black else Color.White
    var lower = 0f
    var upper = 1f
    repeat(8) {
        val amount = (lower + upper) / 2f
        if (themeContrast(surface, lerp(preferred, neutralInk, amount)) >= 4.5f) upper = amount else lower = amount
    }
    return lerp(preferred, neutralInk, upper).takeIf { themeContrast(surface, it) >= 4.5f } ?: neutralInk
}

private fun monochromeScheme(dark: Boolean) = if (dark) darkColorScheme(
    primary = Color(0xFFE6E6E6), onPrimary = Color(0xFF161616),
    primaryContainer = Color(0xFF3B3B3B), onPrimaryContainer = Color(0xFFF5F5F5),
    inversePrimary = Color(0xFF444444),
    secondary = Color(0xFFD0D0D0), onSecondary = Color(0xFF202020),
    secondaryContainer = Color(0xFF373737), onSecondaryContainer = Color(0xFFF0F0F0),
    tertiary = Color(0xFFBDBDBD), onTertiary = Color(0xFF212121),
    tertiaryContainer = Color(0xFF343434), onTertiaryContainer = Color(0xFFEDEDED),
    background = Color(0xFF141414), onBackground = Color(0xFFF3F3F3),
    surface = Color(0xFF202020), onSurface = Color(0xFFF3F3F3),
    surfaceVariant = Color(0xFF383838), onSurfaceVariant = Color(0xFFD0D0D0),
    outline = Color(0xFF9A9A9A), outlineVariant = Color(0xFF555555),
    inverseSurface = Color(0xFFEEEEEE), inverseOnSurface = Color(0xFF242424)
) else lightColorScheme(
    primary = Color(0xFF252525), onPrimary = Color.White,
    primaryContainer = Color(0xFFE8E8E8), onPrimaryContainer = Color(0xFF181818),
    inversePrimary = Color(0xFFD5D5D5),
    secondary = Color(0xFF525252), onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDEDED), onSecondaryContainer = Color(0xFF252525),
    tertiary = Color(0xFF595959), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF0F0F0), onTertiaryContainer = Color(0xFF242424),
    background = Color(0xFFF8F8F8), onBackground = Color(0xFF191919),
    surface = Color.White, onSurface = Color(0xFF191919),
    surfaceVariant = Color(0xFFEBEBEB), onSurfaceVariant = Color(0xFF525252),
    outline = Color(0xFF747474), outlineVariant = Color(0xFFD7D7D7),
    inverseSurface = Color(0xFF2C2C2C), inverseOnSurface = Color(0xFFF5F5F5)
)

private fun lightScheme(palette: Int) = when (palette) {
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
        primary = Color(0xFF9A563E), onPrimary = Color(0xFFFFFCF7),
        primaryContainer = Color(0xFFF9E3D6), onPrimaryContainer = Color(0xFF542B1C),
        inversePrimary = Color(0xFFFFB694),
        secondary = Color(0xFF80604A), onSecondary = Color(0xFFFFFCF7),
        secondaryContainer = Color(0xFFF7ECDD), onSecondaryContainer = Color(0xFF4B3321),
        tertiary = Color(0xFF4E6441), onTertiary = Color.White,
        tertiaryContainer = Color(0xFFEBEEDC), onTertiaryContainer = Color(0xFF2C4027),
        background = Color(0xFFFCF6EE), surface = Color(0xFFFFFCF7),
        surfaceVariant = Color(0xFFF5EADF), onBackground = Color(0xFF32251D),
        onSurface = Color(0xFF32251D), onSurfaceVariant = Color(0xFF6D574B),
        outline = Color(0xFF8A7060), outlineVariant = Color(0xFFEAD7C9),
        inverseSurface = Color(0xFF3A2C24), inverseOnSurface = Color(0xFFFFEDDE)
    )
}

private fun darkScheme(palette: Int) = when (palette) {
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
        primary = Color(0xFFFFB694), onPrimary = Color(0xFF522817),
        primaryContainer = Color(0xFF663D2D), onPrimaryContainer = Color(0xFFFFDBCA),
        inversePrimary = Color(0xFF934A31),
        secondary = Color(0xFFDFC0A3), onSecondary = Color(0xFF402B1A),
        secondaryContainer = Color(0xFF4E3A2A), onSecondaryContainer = Color(0xFFF5DDC4),
        tertiary = Color(0xFFBDCEA5), onTertiary = Color(0xFF293723),
        tertiaryContainer = Color(0xFF3B4B30), onTertiaryContainer = Color(0xFFE2EBCD),
        background = Color(0xFF1F1814), surface = Color(0xFF2A211C),
        surfaceVariant = Color(0xFF423229), onBackground = Color(0xFFF6E6DA),
        onSurface = Color(0xFFF6E6DA), onSurfaceVariant = Color(0xFFDEBFAE),
        outline = Color(0xFFA78B7B), outlineVariant = Color(0xFF594438),
        inverseSurface = Color(0xFFF6E6DA), inverseOnSurface = Color(0xFF3A2C24)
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

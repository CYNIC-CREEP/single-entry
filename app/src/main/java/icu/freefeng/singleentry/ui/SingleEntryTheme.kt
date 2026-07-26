package icu.freefeng.singleentry.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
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

val themePalettes = listOf(
    ThemePaletteInfo("蜜桃奶油", "温暖柔软", Color(0xFFE46F65), Color(0xFFB38B7F)),
    ThemePaletteInfo("青瓷薄荷", "清爽克制", Color(0xFF4F8F80), Color(0xFF86A59D)),
    ThemePaletteInfo("雾霭香芋", "安静柔和", Color(0xFF766AA6), Color(0xFFA08FAE)),
    ThemePaletteInfo("燕麦焦糖", "自然沉稳", Color(0xFF9A6B3E), Color(0xFFAA9277))
)

val LocalLayoutScale = staticCompositionLocalOf { 1f }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SingleEntryTheme(preferences: AppPreferences, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val palette = preferences.themePalette.coerceIn(themePalettes.indices)
    val targetColors = if (preferences.nightMode) darkScheme(palette) else lightScheme(palette)
    val colors = animateColorScheme(targetColors)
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
        colorScheme = colors,
        typography = personalizedTypography(fontScale, fontFamily)
    ) {
        CompositionLocalProvider(
            LocalLayoutScale provides layoutScale,
            LocalRippleConfiguration provides null,
            content = content
        )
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
private fun animateColorScheme(target: ColorScheme): ColorScheme {
    @Composable
    fun animated(color: Color, label: String): Color {
        val value by animateColorAsState(color, tween(360, easing = FastOutSlowInEasing), label = label)
        return value
    }
    return target.copy(
        primary = animated(target.primary, "theme_primary"),
        onPrimary = animated(target.onPrimary, "theme_on_primary"),
        primaryContainer = animated(target.primaryContainer, "theme_primary_container"),
        onPrimaryContainer = animated(target.onPrimaryContainer, "theme_on_primary_container"),
        secondary = animated(target.secondary, "theme_secondary"),
        onSecondary = animated(target.onSecondary, "theme_on_secondary"),
        secondaryContainer = animated(target.secondaryContainer, "theme_secondary_container"),
        onSecondaryContainer = animated(target.onSecondaryContainer, "theme_on_secondary_container"),
        tertiary = animated(target.tertiary, "theme_tertiary"),
        tertiaryContainer = animated(target.tertiaryContainer, "theme_tertiary_container"),
        background = animated(target.background, "theme_background"),
        onBackground = animated(target.onBackground, "theme_on_background"),
        surface = animated(target.surface, "theme_surface"),
        onSurface = animated(target.onSurface, "theme_on_surface"),
        surfaceVariant = animated(target.surfaceVariant, "theme_surface_variant"),
        outline = animated(target.outline, "theme_outline")
    )
}

private fun lightScheme(palette: Int) = when (palette) {
    1 -> lightColorScheme(
        primary = Color(0xFF4F8F80), onPrimary = Color.White,
        primaryContainer = Color(0xFFD5EAE3), onPrimaryContainer = Color(0xFF173A32),
        secondary = Color(0xFF66877F), secondaryContainer = Color(0xFFE1ECE8),
        tertiary = Color(0xFF6F8275), tertiaryContainer = Color(0xFFE4ECE5),
        background = Color(0xFFF6FAF8), surface = Color(0xFFFCFEFD),
        surfaceVariant = Color(0xFFE5EEEA), onBackground = Color(0xFF1B2522),
        onSurface = Color(0xFF1B2522), outline = Color(0xFF71807B)
    )
    2 -> lightColorScheme(
        primary = Color(0xFF766AA6), onPrimary = Color.White,
        primaryContainer = Color(0xFFE5E0F2), onPrimaryContainer = Color(0xFF302A51),
        secondary = Color(0xFF81758D), secondaryContainer = Color(0xFFECE6F0),
        tertiary = Color(0xFF7B758E), tertiaryContainer = Color(0xFFE9E6F0),
        background = Color(0xFFF9F7FC), surface = Color(0xFFFDFBFF),
        surfaceVariant = Color(0xFFEAE6EF), onBackground = Color(0xFF211F27),
        onSurface = Color(0xFF211F27), outline = Color(0xFF7B7782)
    )
    3 -> lightColorScheme(
        primary = Color(0xFF9A6B3E), onPrimary = Color.White,
        primaryContainer = Color(0xFFF0DFCE), onPrimaryContainer = Color(0xFF442C18),
        secondary = Color(0xFF7A6A58), secondaryContainer = Color(0xFFECE3D9),
        tertiary = Color(0xFF8B795F), tertiaryContainer = Color(0xFFEDE5D9),
        background = Color(0xFFFBF8F3), surface = Color(0xFFFFFCF8),
        surfaceVariant = Color(0xFFEDE7DF), onBackground = Color(0xFF28231E),
        onSurface = Color(0xFF28231E), outline = Color(0xFF80776E)
    )
    else -> lightColorScheme(
        primary = Color(0xFFE46F65), onPrimary = Color.White,
        primaryContainer = Color(0xFFF9DAD4), onPrimaryContainer = Color(0xFF4A2421),
        secondary = Color(0xFF9A7167), onSecondary = Color.White,
        secondaryContainer = Color(0xFFF1E2DD), onSecondaryContainer = Color(0xFF3D2B27),
        tertiary = Color(0xFFA47C58), tertiaryContainer = Color(0xFFF2E3D3),
        background = Color(0xFFFFF9F4), surface = Color(0xFFFFFCF9),
        surfaceVariant = Color(0xFFF2E7E1), onBackground = Color(0xFF2E2724),
        onSurface = Color(0xFF2E2724), outline = Color(0xFF887770)
    )
}

private fun darkScheme(palette: Int) = when (palette) {
    1 -> darkColorScheme(
        primary = Color(0xFF9BCBBE), primaryContainer = Color(0xFF315E54),
        secondary = Color(0xFFAFC7C0), secondaryContainer = Color(0xFF455E57),
        tertiary = Color(0xFFB9C8BE), background = Color(0xFF121A18),
        surface = Color(0xFF19221F), surfaceVariant = Color(0xFF3B4945),
        onBackground = Color(0xFFDDE8E4), onSurface = Color(0xFFDDE8E4)
    )
    2 -> darkColorScheme(
        primary = Color(0xFFC6BCE6), primaryContainer = Color(0xFF554C7A),
        secondary = Color(0xFFC9BECE), secondaryContainer = Color(0xFF5C5262),
        tertiary = Color(0xFFC5C0D2), background = Color(0xFF18161C),
        surface = Color(0xFF211E25), surfaceVariant = Color(0xFF48434D),
        onBackground = Color(0xFFEAE1ED), onSurface = Color(0xFFEAE1ED)
    )
    3 -> darkColorScheme(
        primary = Color(0xFFDDB58D), primaryContainer = Color(0xFF67472B),
        secondary = Color(0xFFC7B8A7), secondaryContainer = Color(0xFF5A4D40),
        tertiary = Color(0xFFD0BEA4), background = Color(0xFF1C1814),
        surface = Color(0xFF25201B), surfaceVariant = Color(0xFF4C453D),
        onBackground = Color(0xFFEDE2D4), onSurface = Color(0xFFEDE2D4)
    )
    else -> darkColorScheme(
        primary = Color(0xFFFFB4AB), onPrimary = Color(0xFF5D1F1A),
        primaryContainer = Color(0xFF7B3D38), secondary = Color(0xFFD7B9B0),
        secondaryContainer = Color(0xFF5B4742), tertiary = Color(0xFFD7B89B),
        background = Color(0xFF1C1715), surface = Color(0xFF251F1D),
        surfaceVariant = Color(0xFF4D433F), onBackground = Color(0xFFEDE0DB),
        onSurface = Color(0xFFECE0DA), outline = Color(0xFFD0B8B1)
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

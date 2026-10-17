package icu.freefeng.singleentry.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import icu.freefeng.singleentry.data.AppPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemePaletteCompatibilityTest {
    @Test fun bottomBarSelectionFollowsEveryPaletteInBothModes() {
        listOf(false, true).forEach { dark ->
            val fills = themePalettes.indices.map { bottomBarSelectedFill(themeColorScheme(it, dark)) }
            assertEquals(themePalettes.size, fills.toSet().size)
            themePalettes.indices.forEach { index ->
                val colors = themeColorScheme(index, dark)
                val levels = listOf(fills[index].luminance(), colors.onPrimaryContainer.luminance()).sorted()
                assertTrue((levels[1] + 0.05f) / (levels[0] + 0.05f) >= 4.5f)
            }
        }
    }
    @Test
    fun oldDefaultAndMissingBackupPreferenceUseOffWhiteWhileOtherIdsStayStable() {
        assertEquals(0, AppPreferences().themePalette)
        assertEquals("暖米白", themePalettes[0].name)
        assertEquals(8, themePalettes.size)
        assertEquals("石墨夜色", themePalettes[GRAPHITE_THEME_PALETTE].name)
        assertEquals(Color(0xFFEEEAE1), themeColorScheme(0, false).primaryContainer)
        assertEquals(Color(0xFF4F8F80), themeColorScheme(1, false).primary)
        assertEquals(Color(0xFF397FB8), themeColorScheme(5, false).primary)
    }

    @Test
    fun offWhitePaletteKeepsReadableTextInBothLightAndDarkModes() {
        listOf(false, true).forEach { dark ->
            val scheme = themeColorScheme(0, dark)
            listOf(
                scheme.surface to scheme.onSurface,
                scheme.primaryContainer to scheme.onPrimaryContainer,
                scheme.primary to scheme.onPrimary
            ).forEach { (background, text) ->
                val luminances = listOf(background.luminance(), text.luminance()).sorted()
                assertTrue("insufficient text contrast in dark=$dark", (luminances[1] + 0.05f) / (luminances[0] + 0.05f) >= 4.5f)
            }
        }
    }
}

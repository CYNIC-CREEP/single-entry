package icu.freefeng.singleentry.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import icu.freefeng.singleentry.data.AppPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemePaletteCompatibilityTest {
    @Test fun bottomBarSelectionFollowsEveryPaletteInBothModes() {
        listOf(false, true).forEach { dark ->
            val fills = themePalettes.keys.map { bottomBarSelectedFill(themeColorScheme(it, dark)) }
            assertEquals(themePalettes.size, fills.toSet().size)
            themePalettes.keys.forEachIndexed { position, index ->
                val colors = themeColorScheme(index, dark)
                val levels = listOf(fills[position].luminance(), colors.onPrimaryContainer.luminance()).sorted()
                assertTrue((levels[1] + 0.05f) / (levels[0] + 0.05f) >= 4.5f)
            }
        }
    }
    @Test
    fun defaultAndRetiredGreenUseMonochromeWhileOtherIdsStayStable() {
        assertEquals(0, AppPreferences().themePalette)
        assertEquals("黑白", themePalettes.getValue(0).name)
        assertEquals(Color.White, themePalettes.getValue(0).primary)
        assertEquals(8, themePalettes.size)
        assertEquals("石墨夜色", themePalettes.getValue(GRAPHITE_THEME_PALETTE).name)
        assertEquals("暖纸陶橘", themePalettes.getValue(8).name)
        assertEquals(Color(0xFFE8E8E8), themeColorScheme(0, false).primaryContainer)
        assertTrue(1 !in themePalettes)
        assertEquals(0, availableThemePalette(1))
        assertEquals(themeColorScheme(0, false).primary, themeColorScheme(1, false).primary)
        assertEquals(Color(0xFF397FB8), themeColorScheme(5, false).primary)
    }

    @Test
    fun themeRevealCircleReachesTheCornerFurthestFromTheButton() {
        assertEquals(5f, themeRevealRadius(Offset(3f, 0f), width = 3f, height = 4f), 0.001f)
        assertEquals(7f, themeRevealRadius(Offset(3f, 0f), width = 3f, height = 4f, fadeWidth = 2f), 0.001f)
        assertEquals(5f, themeRevealRadius(Offset(0f, 4f), width = 3f, height = 4f), 0.001f)
        assertEquals(2.5f, themeRevealRadius(Offset(1.5f, 2f), width = 3f, height = 4f), 0.001f)
    }

    @Test
    fun monochromePaletteKeepsReadableTextInBothLightAndDarkModes() {
        listOf(false, true).forEach { dark ->
            val scheme = themeColorScheme(0, dark)
            listOf(
                scheme.surface to scheme.onSurface,
                scheme.surfaceContainerHigh to scheme.onSurfaceVariant,
                scheme.background to scheme.onBackground,
                scheme.primaryContainer to scheme.onPrimaryContainer,
                scheme.primary to scheme.onPrimary
            ).forEach { (background, text) ->
                val luminances = listOf(background.luminance(), text.luminance()).sorted()
                assertTrue("insufficient text contrast in dark=$dark", (luminances[1] + 0.05f) / (luminances[0] + 0.05f) >= 4.5f)
            }
        }
    }

    @Test
    fun lightDarkTransitionKeepsTextReadableAtEverySample() {
        val light = themeColorScheme(0, false)
        val dark = themeColorScheme(0, true)
        listOf(light to dark, dark to light).forEach { (from, to) ->
            for (step in 0..100) {
                val scheme = lerpColorScheme(from, to, step / 100f)
                listOf(
                    scheme.background to scheme.onBackground,
                    scheme.surface to scheme.onSurface,
                    scheme.primaryContainer to scheme.onPrimaryContainer,
                    scheme.surfaceVariant to scheme.onSurfaceVariant,
                ).forEach { (background, text) ->
                    assertTrue("insufficient contrast at step $step", themeContrast(background, text) >= 4.5f)
                }
            }
        }
    }
}

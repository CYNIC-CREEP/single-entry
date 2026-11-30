package icu.freefeng.singleentry.ui

import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class AnalysisCardStyleTest {
    @Test fun shadowLayersAreFaintFillsAndRemainSubtleInEveryTheme() {
        listOf(false, true).forEach { dark ->
            themePalettes.keys.forEach { palette ->
                val colors = themeColorScheme(palette, dark)
                val shadow = analysisCardShadowColor(colors)
                assertTrue(shadow.alpha in 0.005f..0.03f)
                if (dark) {
                    assertEquals(0f, shadow.red, 0.001f)
                    assertEquals(0f, shadow.green, 0.001f)
                    assertEquals(0f, shadow.blue, 0.001f)
                } else {
                    assertEquals(colors.onSurface.red, shadow.red, 0.001f)
                    assertEquals(colors.onSurface.green, shadow.green, 0.001f)
                    assertEquals(colors.onSurface.blue, shadow.blue, 0.001f)
                }
            }
        }
    }

    @Test fun balanceContainerCoordinatesWithEveryPaletteAndKeepsReadableText() {
        listOf(false, true).forEach { dark ->
            val containers = themePalettes.keys.map { palette ->
                val colors = themeColorScheme(palette, dark)
                val container = analysisBalanceContainer(colors)
                assertNotEquals(colors.primaryContainer, container)
                val levels = listOf(container.luminance(), colors.onSurface.luminance()).sorted()
                assertTrue("balance contrast palette=$palette dark=$dark", (levels[1] + 0.05f) / (levels[0] + 0.05f) >= 4.5f)
                container
            }
            assertEquals(themePalettes.size, containers.toSet().size)
        }
    }

    @Test fun warmPaperAndHoneyBalanceCardsUseALightBrownRatherThanYellow() {
        listOf(8, 4).forEach { palette ->
            val balance = analysisBalanceContainer(themeColorScheme(palette, false))
            assertTrue(balance.red > balance.green && balance.green > balance.blue)
            assertTrue(balance.luminance() > 0.65f)
            assertTrue(balance.red - balance.blue < 0.2f)
        }
    }

    @Test fun monochromeBalanceCardsAreNeutral() {
        listOf(false, true).forEach { dark ->
            val balance = analysisBalanceContainer(themeColorScheme(0, dark))
            assertEquals(balance.red, balance.green, 0.001f)
            assertEquals(balance.green, balance.blue, 0.001f)
        }
    }

    @Test fun balanceTintDoesNotJumpHalfwayThroughANightModeTransition() {
        val light = themeColorScheme(4, false)
        val dark = themeColorScheme(4, true)
        var previous = analysisBalanceContainer(light)
        for (step in 1..100) {
            val fraction = step / 100f
            val current = analysisBalanceContainer(light.copy(
                surface = lerp(light.surface, dark.surface, fraction),
                secondaryContainer = lerp(light.secondaryContainer, dark.secondaryContainer, fraction)
            ))
            assertTrue(abs(current.red - previous.red) < 0.03f)
            assertTrue(abs(current.green - previous.green) < 0.03f)
            assertTrue(abs(current.blue - previous.blue) < 0.03f)
            previous = current
        }
    }
}

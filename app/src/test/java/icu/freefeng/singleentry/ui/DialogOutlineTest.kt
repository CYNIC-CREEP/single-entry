package icu.freefeng.singleentry.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DialogOutlineTest {
    @Test
    fun dayOutlineIsLighterAndFocusOffersAdditionalContrast() {
        val surface = Color.White
        val outline = Color(0xFF747474)
        val resting = softenedDialogOutline(surface, outline, focused = false)
        val focused = softenedDialogOutline(surface, outline, focused = true)
        assertTrue(outline.luminance() < focused.luminance())
        assertTrue(focused.luminance() < resting.luminance())
        assertTrue(resting.luminance() < surface.luminance())
        assertEquals(1f, resting.alpha, 0f)
    }

    @Test
    fun nightOutlineUsesTheSameHierarchyAgainstTheDarkSurface() {
        val surface = Color(0xFF1C1C1C)
        val outline = Color(0xFF9A9A9A)
        val resting = softenedDialogOutline(surface, outline, focused = false)
        val focused = softenedDialogOutline(surface, outline, focused = true)
        assertTrue(surface.luminance() < resting.luminance())
        assertTrue(resting.luminance() < focused.luminance())
        assertTrue(focused.luminance() < outline.luminance())
        assertEquals(1f, focused.alpha, 0f)
    }
}

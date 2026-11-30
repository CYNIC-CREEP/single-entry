package icu.freefeng.singleentry.ui

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SubpageTransitionTest {
    private val origin = Rect(24f, 180f, 336f, 238f)
    private val screen = Rect(0f, 0f, 360f, 780f)

    @Test
    fun expansionUsesOneProgressForAllEdgesAndReturnsOverTheSameGeometry() {
        val opening = (0..100).map { subpageFrame(origin, screen, 18f, it / 100f) }
        val returning = (100 downTo 0).map { subpageFrame(origin, screen, 18f, it / 100f) }
        assertEquals(opening, returning.reversed())
        assertEquals(origin, opening.first().bounds)
        assertEquals(screen, opening.last().bounds)
        assertEquals(18f, opening.first().radius, 0.001f)
        assertEquals(0f, opening.last().radius, 0.001f)
        opening.forEach { frame ->
            val bounds = frame.bounds
            val p = frame.backgroundProgress
            assertEquals(p, (origin.top - bounds.top) / origin.top, 0.001f)
            assertEquals(p, (bounds.bottom - origin.bottom) / (screen.bottom - origin.bottom), 0.001f)
            assertEquals(p, (origin.left - bounds.left) / origin.left, 0.001f)
            assertEquals(p, (bounds.right - origin.right) / (screen.right - origin.right), 0.001f)
            assertEquals("Content must stay visible throughout the handoff", 1f, frame.sourceAlpha + frame.childAlpha, 0.001f)
        }
        assertTrue(opening.any { it.sourceAlpha in 0.25f..0.75f && it.childAlpha in 0.25f..0.75f })
        assertTrue(opening.dropLast(2).all { it.backgroundProgress < 1f })
        assertEquals(0f, opening.first().childAlpha, 0.001f)
        assertEquals(1f, opening.last().childAlpha, 0.001f)
    }

    @Test
    fun clippedOffscreenOrOversizedSourcesFallBackToImmediateNavigation() {
        val size = IntSize(360, 780)
        assertTrue(isVisibleSubpageOrigin(origin, origin, size))
        assertFalse(isVisibleSubpageOrigin(origin, Rect(24f, 190f, 336f, 238f), size))
        assertFalse(isVisibleSubpageOrigin(origin, origin, IntSize(320, 650)))
        assertFalse(isVisibleSubpageOrigin(screen, screen, size))
        assertFalse(isVisibleSubpageOrigin(Rect.Zero, Rect.Zero, size))
    }
}

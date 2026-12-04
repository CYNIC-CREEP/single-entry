package icu.freefeng.singleentry.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

class BottomLensGeometryTest {
    private val bar = Size(144f, 56f)
    private val leftSlot = Rect(4f, 4f, 72f, 52f)
    private val rightSlot = Rect(72f, 4f, 140f, 52f)

    private fun lens(slot: Rect, pressure: Float, density: Float = 1f, x: Float = slot.center.x): Rect {
        val size = Size(bar.width * density, bar.height * density)
        return bottomLensBounds(
            slot,
            x,
            size,
            bottomRailBounds(size, pressure, 3f * density),
            pressure,
            gap = 4f * density,
            overhang = 3f * density
        )
    }

    @Test
    fun restingLensUsesTheSameGapOnItsThreeOuterEdges() {
        val left = lens(leftSlot, 0f)
        val right = lens(rightSlot, 0f)
        assertEquals(4f, left.top, 0.001f)
        assertEquals(left.top, bar.height - left.bottom, 0.001f)
        assertEquals(left.top, left.left, 0.001f)
        assertEquals(right.top, bar.height - right.bottom, 0.001f)
        assertEquals(right.top, bar.width - right.right, 0.001f)
        assertEquals(leftSlot, left)
        assertEquals(rightSlot, right)
    }

    @Test
    fun restingCornersKeepAConstantGapAlongBothCaps() {
        val railRadius = bar.height / 2f
        listOf(leftSlot to -1f, rightSlot to 1f).forEach { (slot, side) ->
            val rest = lens(slot, 0f)
            val restRadius = rest.height / 2f
            val railCenter = Offset(if (side < 0f) railRadius else bar.width - railRadius, railRadius)
            val lensCenter = Offset(if (side < 0f) rest.left + restRadius else rest.right - restRadius, rest.center.y)
            assertEquals(railCenter, lensCenter)
            for (degrees in -90..90 step 15) {
                val angle = Math.toRadians(degrees.toDouble())
                val direction = Offset(side * cos(angle).toFloat(), sin(angle).toFloat())
                val railPoint = railCenter + direction * railRadius
                val lensPoint = lensCenter + direction * restRadius
                assertEquals(4f, (railPoint - lensPoint).getDistance(), 0.001f)
            }
        }
    }

    @Test
    fun pressingEnlargesTheRailAndLiftsTheSingleBubbleBeyondIt() {
        val slot = leftSlot
        val rail = bottomRailBounds(bar, 1f, 3f)
        val rest = lens(slot, 0f)
        val half = lens(slot, 0.5f)
        val pressed = lens(slot, 1f)
        assertEquals(bar.width * 1.04f, rail.width, 0.001f)
        assertEquals(bar.height * 1.10f, rail.height, 0.001f)
        assertTrue(rail.bottom <= bar.height + 3f)
        assertEquals(rest.width * 1.13f, pressed.width, 0.001f)
        assertEquals(rest.height * 1.40f, pressed.height, 0.001f)
        assertTrue(pressed.height / pressed.width > rest.height / rest.width)
        assertTrue(pressed.top < rail.top)
        assertTrue(pressed.bottom <= rail.bottom + 3f)
        assertTrue(half.top in pressed.top..rest.top)
        assertTrue(half.width in rest.width..pressed.width)
    }

    @Test
    fun outerBubblesStayInsideTheAllowanceAndMirrorInRtl() {
        val left = lens(leftSlot, 1f)
        val right = lens(rightSlot, 1f)
        assertEquals(bar.width - left.left, right.right, 0.001f)
        assertEquals(bar.width - left.right, right.left, 0.001f)
        assertEquals(left.top, right.top, 0.001f)
        assertEquals(left.bottom, right.bottom, 0.001f)
        val rail = bottomRailBounds(bar, 1f, 3f)
        assertTrue(left.left >= rail.left - 3f && right.right <= rail.right + 3f)
    }

    @Test
    fun growthKeepsTheSameProportionsWhenDensityDoubles() {
        val result = lens(leftSlot, 0.9f, x = bar.width / 2f)
        val doubled = lens(Rect(8f, 8f, 144f, 104f), 0.9f, density = 2f, x = bar.width)
        assertEquals(result.width * 2, doubled.width, 0.001f)
        assertEquals(result.height * 2, doubled.height, 0.001f)
    }

    @Test
    fun waterWaveSwellsAndReboundsWithoutChangingTheRestingGap() {
        val rest = lens(leftSlot, 0f)
        assertEquals(rest, bottomLensFluidBounds(rest, 0f))
        val crest = bottomLensFluidBounds(rest, 0.8f)
        val rebound = bottomLensFluidBounds(rest, -0.8f)
        assertEquals(rest.center.x, crest.center.x, 0.001f)
        assertEquals(crest.width, rebound.width, 0.001f)
        assertTrue(crest.width > rest.width)
        assertTrue(crest.height > rest.height)
        assertTrue(rebound.height < rest.height)
    }

    @Test
    fun dragTracksBetweenMeasuredCentersAndDropsOnTheNearestTabInEitherDirection() {
        val left = leftSlot
        val right = rightSlot
        val ltr = mapOf(RootTab.HOME to left, RootTab.PROFILE to right)
        val rtl = mapOf(RootTab.HOME to right, RootTab.PROFILE to left)
        val drag = bottomBarDragCenter(ltr, right.center.x, -40f)
        assertEquals(66f, drag, 0f)
        assertEquals(drag, lens(left, 1f, x = drag).center.x, 0.001f)
        assertEquals(RootTab.HOME, bottomBarTargetAt(ltr, drag))
        val leftEnd = bottomBarDragCenter(ltr, right.center.x, -500f)
        val rightEnd = bottomBarDragCenter(rtl, left.center.x, 500f)
        assertEquals(left.center.x, leftEnd, 0f)
        assertEquals(right.center.x, rightEnd, 0f)
        assertEquals(RootTab.HOME, bottomBarTargetAt(ltr, leftEnd))
        assertEquals(RootTab.HOME, bottomBarTargetAt(rtl, rightEnd))
    }
}

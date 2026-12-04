package icu.freefeng.singleentry.ui.screens

import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoundedTriangleIconTest {
    @Test
    fun triangleIsEquilateralAndCenteredAtDifferentAspectRatios() {
        listOf(Size(24f, 24f), Size(36f, 20f)).forEach { viewport ->
            val (apex, right, left) = triangleIconVertices(viewport)
            val side = (right - left).getDistance()
            assertEquals(side, (right - apex).getDistance(), 0.001f)
            assertEquals(side, (left - apex).getDistance(), 0.001f)
            assertEquals(viewport.width / 2f, apex.x, 0.001f)
            assertEquals(viewport.height / 2f, (apex.y + right.y) / 2f, 0.001f)
            assertTrue(right.y - apex.y < viewport.minDimension * 0.60f)
        }
    }
}

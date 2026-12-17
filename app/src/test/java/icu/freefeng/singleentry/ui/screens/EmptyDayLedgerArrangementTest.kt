package icu.freefeng.singleentry.ui.screens

import androidx.compose.ui.unit.Density
import org.junit.Assert.assertArrayEquals
import org.junit.Test

class EmptyDayLedgerArrangementTest {
    private fun positions(viewport: Int, heights: IntArray, density: Float = 1f): IntArray {
        val positions = IntArray(heights.size)
        with(EmptyDayLedgerArrangement) {
            Density(density).arrange(viewport, heights, positions)
        }
        return positions
    }

    @Test fun onlyHintIsCenteredBelowTheHeading() {
        assertArrayEquals(intArrayOf(0, 110, 383), positions(640, intArrayOf(100, 30, 24)))
    }

    @Test fun weeklyCardAndWrappedHintUseTheirMeasuredHeights() {
        assertArrayEquals(intArrayOf(0, 200, 316, 700), positions(1080, intArrayOf(180, 96, 64, 80), 2f))
    }

    @Test fun shortViewportNeverPullsHintOverTheHeading() {
        assertArrayEquals(intArrayOf(0, 110, 150), positions(140, intArrayOf(100, 30, 24)))
    }
}

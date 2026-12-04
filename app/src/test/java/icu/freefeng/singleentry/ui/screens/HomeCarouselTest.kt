package icu.freefeng.singleentry.ui.screens

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeCarouselTest {
    @Test
    fun rightSwipesWrapTodayToYearThenMonth() {
        val periods = HomeSpendingPeriod.entries
        val today = homeCarouselMiddle(periods.size, HomeSpendingPeriod.Today.ordinal)

        assertEquals(HomeSpendingPeriod.Today, periods[homeCarouselIndex(today, periods.size)])
        assertEquals(HomeSpendingPeriod.Year, periods[homeCarouselIndex(today - 1, periods.size)])
        assertEquals(HomeSpendingPeriod.Month, periods[homeCarouselIndex(today - 2, periods.size)])
        assertEquals(HomeSpendingPeriod.Week, periods[homeCarouselIndex(today + 1, periods.size)])
        assertEquals(HomeSpendingPeriod.Month, periods[homeCarouselIndex(today + 2, periods.size)])
    }

    @Test
    fun lowerCarouselShowsAnalysisInBothSwipeDirectionsAndRecentersWithoutChangingItems() {
        val budget = homeCarouselMiddle(itemCount = 2, index = 0)
        assertEquals(1, homeCarouselIndex(budget - 1, itemCount = 2))
        assertEquals(1, homeCarouselIndex(budget + 1, itemCount = 2))
        assertEquals(0, homeCarouselIndex(budget + 2, itemCount = 2))
        assertNull(homeCarouselRecenter(page = budget, itemCount = 2))
        assertEquals(budget + 1, homeCarouselRecenter(page = 1, itemCount = 2))
        assertEquals(budget, homeCarouselRecenter(page = budget * 2 - 2, itemCount = 2))
    }

    @Test
    fun budgetShadowFadesInAsTheBudgetClearsTheFrontCard() {
        fun opacity(visibleHeight: Int) = homeBudgetShadowOpacity(visibleHeight, fullHeight = 80, gap = 8)

        assertEquals(0f, opacity(0), 0f)
        assertEquals(0f, opacity(42), 0f)
        assertEquals(0f, opacity(72), 0f)
        assertEquals(0.5f, opacity(76), 0f)
        assertEquals(1f, opacity(80), 0f)
    }

    @Test
    fun budgetKeepsItsFullHeightWhileSlidingOutOfTheStack() {
        val spendingHeight = 60
        val budgetHeight = 56
        val gap = 8
        fun frame(revealed: Int) = homeBudgetStackFrame(spendingHeight, budgetHeight, gap, revealed)

        assertEquals(HomeBudgetStackFrame(budgetTop = 4, layoutHeight = 60), frame(0))
        assertEquals(HomeBudgetStackFrame(budgetTop = 32, layoutHeight = 88), frame(28))
        assertTrue(frame(28).budgetTop < spendingHeight)
        assertEquals(HomeBudgetStackFrame(budgetTop = 68, layoutHeight = 124), frame(64))
        (0..64).forEach { revealed ->
            val current = frame(revealed)
            assertEquals(spendingHeight + revealed, current.layoutHeight)
            assertEquals(budgetHeight, current.layoutHeight - current.budgetTop)
        }
        assertEquals(frame(64), frame(70))
        assertEquals(frame(0), frame(-8))
    }

    @Test
    fun tallBudgetCardSharesTheFrontBottomBeforeItSlidesOut() {
        assertEquals(HomeBudgetStackFrame(budgetTop = -16, layoutHeight = 56), homeBudgetStackFrame(56, 72, 8, 0))
        assertEquals(HomeBudgetStackFrame(budgetTop = -8, layoutHeight = 64), homeBudgetStackFrame(56, 72, 8, 8))
        assertEquals(HomeBudgetStackFrame(budgetTop = 64, layoutHeight = 136), homeBudgetStackFrame(56, 72, 8, 80))
    }

    @Test
    fun fullWidthCarouselKeepsTheNeighborBeyondTheViewportAtRest() {
        val viewport = 385.dp
        listOf(18.dp, 23.dp, 36.dp).forEach { inset ->
            val cardWidth = viewport - inset * 2
            val nextCardLeft = inset + cardWidth + homeCarouselSpacing(inset)
            assertEquals(viewport + 5.dp, nextCardLeft)
        }
    }

    @Test
    fun budgetRevealUsesTheSharedDragOffsetAndRestoresTheSettledStateBeforeMeasurement() {
        fun reveal(drag: Float, expanded: Boolean = false) =
            homeBudgetRevealPixels(fullHeight = 80, dragOffset = drag, expanded = expanded)

        assertEquals(0, reveal(0f))
        assertEquals(30, reveal(30f))
        assertEquals(30, reveal(30f, expanded = true))
        assertEquals(80, reveal(95f))
        assertEquals(0, reveal(-5f))
        assertEquals(0, reveal(drag = Float.NaN))
        assertEquals(80, reveal(drag = Float.NaN, expanded = true))
    }
}

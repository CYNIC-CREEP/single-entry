package icu.freefeng.singleentry.ui.screens

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LedgerSwipeRevealTest {
    @Test
    fun fastShortSwipesSettleInTheDirectionOfTravel() {
        assertTrue(ledgerSwipeShouldReveal(0.16f, false, 600f, 500f))
        assertFalse(ledgerSwipeShouldReveal(0.91f, true, -600f, 500f))
    }

    @Test
    fun slowGesturesRequireEnoughDistanceToChangeThePreviousState() {
        assertFalse(ledgerSwipeShouldReveal(0.35f, false, 30f, 500f))
        assertTrue(ledgerSwipeShouldReveal(0.36f, false, 30f, 500f))
        assertTrue(ledgerSwipeShouldReveal(0.86f, true, -30f, 500f))
        assertFalse(ledgerSwipeShouldReveal(0.80f, true, -30f, 500f))
    }
}

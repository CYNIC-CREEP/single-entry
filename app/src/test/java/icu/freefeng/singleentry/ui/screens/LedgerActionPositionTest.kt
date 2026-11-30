package icu.freefeng.singleentry.ui.screens

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class LedgerActionPositionTest {
    @Test fun actionSitsAboveTheMeasuredDockAndLeavesRoomForTheLastRow() {
        val bottom = ledgerActionBottom(99.dp, 24.dp)
        assertEquals(99.dp, bottom)
        assertEquals(147.dp, ledgerScrollClearance(99.dp, 24.dp, bottom))
        assertEquals(99.dp, ledgerScrollClearance(99.dp, 24.dp, null))
    }

    @Test fun growingTheDockMovesTheActionByTheSameAmount() {
        assertEquals(116.dp, ledgerActionBottom(116.dp, 41.dp))
        assertEquals(164.dp, ledgerScrollClearance(116.dp, 41.dp, 116.dp))
    }

    @Test fun actionUsesSystemInsetWhenThereIsNoDock() {
        val bottom = ledgerActionBottom(null, 24.dp)
        assertEquals(47.dp, bottom)
        assertEquals(95.dp, ledgerScrollClearance(null, 24.dp, bottom))
    }
}

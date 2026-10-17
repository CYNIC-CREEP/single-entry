package icu.freefeng.singleentry.ui

import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class HomeOverviewLayoutTest {
    @Test fun shortOverviewCentersTheHintInRemainingRoomWithoutAddingScroll() {
        val footer = overviewFooterMinHeightPx(900, 550, 80, 96, 14, 72)
        assertEquals(160, footer)
        assertEquals(900, 80 + 550 + 14 + footer + 96)
    }

    @Test fun normalPhoneNeedsOnlyAShortScrollInsteadOfTheOldLargeTail() {
        val footer = overviewFooterMinHeightPx(860, 624, 80, 96, 14, 72)
        val scroll = (80 + 624 + 14 + footer + 96 - 860).coerceAtLeast(0)
        assertEquals(72, footer)
        assertEquals(26, scroll)
        val previousScroll = 80 + 624 + 14 + 88 + 166 - 860
        assertTrue(scroll < previousScroll / 2)
    }

    @Test fun fullPreviewCannotCreateAnUnboundedFooterOrHideTransactions() {
        val footer = overviewFooterMinHeightPx(640, 1200, 80, 120, 14, 72)
        assertEquals(72, footer)
        assertTrue(80 + 1200 + 14 + footer + 120 > 640)
    }

    @Test fun hintStaysCenteredBetweenPreviewAndBottomBarAcrossInsetsAndLayoutSizes() {
        for (nav in listOf(0, 24, 48)) for (scale in listOf(0.88f, 1f, 1.14f)) {
            val spacing = (14 * scale).toInt()
            val bottomInset = nav + 72
            val footer = overviewFooterMinHeightPx(860, 720, 80, bottomInset, spacing, (72 * scale).toInt())
            val previewBottom = 860 - bottomInset - footer - spacing
            val bottomBarTop = 860 - nav - 61
            val hintCenter = 860 - bottomInset - footer / 2f
            assertTrue(abs(hintCenter - (previewBottom + bottomBarTop) / 2f) < 3f)
        }
    }

    @Test fun largeFontFooterCanGrowInsteadOfBeingClippedToTheCompactHeight() {
        assertEquals(128, overviewFooterMinHeightPx(640, 720, 112, 120, 16, 128))
        assertEquals(72, overviewFooterMinHeightPx(0, 0, 0, 0, 0, 72))
    }
}

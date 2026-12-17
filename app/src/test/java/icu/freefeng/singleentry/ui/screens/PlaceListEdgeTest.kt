package icu.freefeng.singleentry.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaceListEdgeTest {
    @Test fun topFadesInAsTheGapDisappearsAndStaysVisibleAfterALetterJump() {
        assertEquals(0f, placeListTopFade(0, 0, 36f), 0f)
        assertEquals(0.5f, placeListTopFade(0, 18, 36f), 0f)
        assertEquals(1f, placeListTopFade(0, 50, 36f), 0f)
        assertEquals(1f, placeListTopFade(12, 0, 36f), 0f)
    }

    @Test fun edgesRespectAvailableSpaceOnShortPages() {
        assertEquals(0f, placeListFadeDepth(0f, 80f), 0f)
        assertEquals(20f, placeListFadeDepth(80f, 80f), 0f)
        assertEquals(24f, placeListFadeDepth(800f, 24f), 0f)
        assertEquals(80f, placeListFadeDepth(800f, 80f), 0f)
        assertEquals(0f, placeListFadeDepth(800f, -2f), 0f)
    }
}

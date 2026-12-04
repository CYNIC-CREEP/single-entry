package icu.freefeng.singleentry.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaceSwipeRowTest {
    @Test
    fun rightwardSwipeRevealsDeleteAndLeftwardSwipeRevealsEdit() {
        assertEquals(PlaceSwipeAction.Delete, placeSwipeTarget(0.6f, null, 0f, 500f))
        assertEquals(PlaceSwipeAction.Edit, placeSwipeTarget(-0.6f, null, 0f, 500f))
        assertEquals(PlaceSwipeAction.Delete, placeSwipeTarget(0.16f, null, 560f, 500f))
        assertEquals(PlaceSwipeAction.Edit, placeSwipeTarget(-0.16f, null, -560f, 500f))
    }

    @Test
    fun shortSwipesAndReverseSwipesCloseWithoutOpeningAnotherAction() {
        assertNull(placeSwipeTarget(0.24f, null, 0f, 500f))
        assertNull(placeSwipeTarget(-0.24f, null, 0f, 500f))
        assertNull(placeSwipeTarget(0.8f, PlaceSwipeAction.Delete, -560f, 500f))
        assertNull(placeSwipeTarget(-0.8f, PlaceSwipeAction.Edit, 560f, 500f))
    }
}

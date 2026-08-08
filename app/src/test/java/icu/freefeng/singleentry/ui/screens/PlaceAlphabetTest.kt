package icu.freefeng.singleentry.ui.screens

import icu.freefeng.singleentry.data.Place
import icu.freefeng.singleentry.data.PlaceKind
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaceAlphabetTest {
    @Test
    fun commonLatinAndChineseNamesUseExpectedInitials() {
        assertEquals('K', PlaceAlphabet.initial("KFC"))
        assertEquals('T', PlaceAlphabet.initial("田三卷馍"))
        assertEquals('H', PlaceAlphabet.initial("海底捞"))
        assertEquals('F', PlaceAlphabet.initial("馥阳鲜生超市"))
    }

    @Test
    fun secondaryChineseCharacterUsesVerifiedInitial() {
        assertEquals('X', PlaceAlphabet.initial("禧九诚食"))
    }

    @Test
    fun managerDefaultsToInitialOrderAndCanSwitchToNewestFirst() {
        val places = listOf(
            Place(1, "詹记桃酥", PlaceKind.BAKERY, createdAt = 30),
            Place(2, "巴黎贝甜", PlaceKind.BAKERY, createdAt = 10),
            Place(3, "好利来", PlaceKind.BAKERY, createdAt = 20)
        )
        assertEquals(listOf("巴黎贝甜", "好利来", "詹记桃酥"), sortedPlacesForDisplay(places, true).map(Place::name))
        assertEquals(listOf("詹记桃酥", "好利来", "巴黎贝甜"), sortedPlacesForDisplay(places, false).map(Place::name))
    }
}

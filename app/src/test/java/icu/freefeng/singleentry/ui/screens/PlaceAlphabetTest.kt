package icu.freefeng.singleentry.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaceAlphabetTest {
    @Test
    fun commonLatinAndChineseNamesUseExpectedInitials() {
        assertEquals('K', PlaceAlphabet.initial("KFC"))
        assertEquals('T', PlaceAlphabet.initial("田三卷馍"))
        assertEquals('H', PlaceAlphabet.initial("海底捞"))
    }

    @Test
    fun secondaryChineseCharacterUsesVerifiedInitial() {
        assertEquals('X', PlaceAlphabet.initial("禧九诚食"))
    }
}

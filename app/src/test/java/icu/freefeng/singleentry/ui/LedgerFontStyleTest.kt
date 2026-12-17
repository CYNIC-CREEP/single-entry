package icu.freefeng.singleentry.ui

import icu.freefeng.singleentry.data.AppPreferences
import org.junit.Assert.assertEquals
import org.junit.Test

class LedgerFontStyleTest {
    @Test
    fun oldDefaultAndDownloadedXiaolaiUseBundledDefault() {
        assertEquals(0, availableLedgerFontStyle(AppPreferences().fontStyle))
        assertEquals(0, availableLedgerFontStyle(2))
        assertEquals(0, availableLedgerFontStyle(9))
    }

    @Test
    fun explicitSerifAndYozaiKeepTheirSavedSlots() {
        assertEquals(1, availableLedgerFontStyle(1))
        assertEquals(3, availableLedgerFontStyle(3))
    }

    @Test
    fun markerGothicRemainsSelectedAfterReload() {
        assertEquals(4, availableLedgerFontStyle(AppPreferences(fontStyle = 4).fontStyle))
    }
}

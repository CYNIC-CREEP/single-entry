package icu.freefeng.singleentry.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class FormattersTest {
    @Test
    fun parsesCommonMoneyInputToCents() {
        assertEquals(1234L, parseCents("12.34"))
        assertEquals(1200L, parseCents("12"))
        assertEquals(1L, parseCents("0.01"))
    }

    @Test
    fun rejectsEmptyZeroAndNegativeAmounts() {
        assertNull(parseCents(""))
        assertNull(parseCents("0"))
        assertNull(parseCents("-5"))
    }

    @Test
    fun roundsExtraPrecisionPredictably() {
        assertEquals(1001L, parseCents("10.005"))
    }

    @Test
    fun signedRmbAlwaysPlacesCurrencySymbolBeforeSign() {
        assertEquals("￥+10.00", formatSignedMoney(1_000))
        assertEquals("￥-10.00", formatSignedMoney(-1_000))
        assertEquals("￥0.00", formatSignedMoney(0))
        assertEquals("￥-92,233,720,368,547,758.08", formatSignedMoney(Long.MIN_VALUE))
    }

    @Test
    fun dayNavigationPreservesDailyGrouping() {
        val base = Calendar.getInstance().apply {
            set(2026, Calendar.JULY, 15, 10, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val next = moveDay(base, 1)
        assertTrue(isSameDay(base, base + 60_000))
        assertFalse(isSameDay(base, next))
        assertTrue(isSameDay(base, moveDay(next, -1)))
    }
}

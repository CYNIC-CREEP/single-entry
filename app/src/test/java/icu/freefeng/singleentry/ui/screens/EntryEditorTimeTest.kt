package icu.freefeng.singleentry.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class EntryEditorTimeTest {
    @Test
    fun `custom clock keeps selected day and replaces time`() {
        val source = Calendar.getInstance().apply {
            set(2026, Calendar.JULY, 3, 9, 41, 37)
            set(Calendar.MILLISECOND, 812)
        }

        val result = Calendar.getInstance().apply {
            timeInMillis = timestampWithClock(source.timeInMillis, 18, 6)
        }

        assertEquals(2026, result.get(Calendar.YEAR))
        assertEquals(Calendar.JULY, result.get(Calendar.MONTH))
        assertEquals(3, result.get(Calendar.DAY_OF_MONTH))
        assertEquals(18, result.get(Calendar.HOUR_OF_DAY))
        assertEquals(6, result.get(Calendar.MINUTE))
        assertEquals(0, result.get(Calendar.SECOND))
        assertEquals(0, result.get(Calendar.MILLISECOND))
    }
}

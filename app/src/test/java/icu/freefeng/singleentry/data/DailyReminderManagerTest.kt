package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class DailyReminderManagerTest {
    private val zone = ZoneId.of("Asia/Shanghai")

    @Test
    fun schedulesLaterTodayWhenReminderTimeHasNotPassed() {
        val now = ZonedDateTime.of(2026, 9, 18, 8, 15, 30, 0, zone)
        val expected = ZonedDateTime.of(2026, 9, 18, 21, 0, 0, 0, zone)

        assertEquals(
            expected.toInstant().toEpochMilli(),
            nextReminderTriggerMillis(now.toInstant().toEpochMilli(), zone, 21, 0)
        )
    }

    @Test
    fun schedulesTomorrowWhenReminderTimeHasPassedOrIsNow() {
        val now = ZonedDateTime.of(2026, 9, 18, 21, 0, 0, 0, zone)
        val expected = ZonedDateTime.of(2026, 9, 19, 21, 0, 0, 0, zone)

        assertEquals(
            expected.toInstant().toEpochMilli(),
            nextReminderTriggerMillis(now.toInstant().toEpochMilli(), zone, 21, 0)
        )
    }

    @Test
    fun clampsInvalidPersistedTimeValues() {
        val now = ZonedDateTime.of(2026, 9, 18, 8, 0, 0, 0, zone)
        val expected = ZonedDateTime.of(2026, 9, 18, 23, 59, 0, 0, zone)

        assertEquals(
            expected.toInstant().toEpochMilli(),
            nextReminderTriggerMillis(now.toInstant().toEpochMilli(), zone, 99, 99)
        )
    }
}

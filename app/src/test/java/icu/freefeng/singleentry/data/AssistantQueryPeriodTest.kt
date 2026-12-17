package icu.freefeng.singleentry.data

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class AssistantQueryPeriodTest {
    private val today = LocalDate.of(2026, 10, 21)
    private fun assertRange(question: String, start: String?, end: String) {
        val period = assistantQueryPeriod(question, today)
        assertNull(period.error)
        assertEquals(question, start?.let(LocalDate::parse), period.start)
        assertEquals(question, LocalDate.parse(end), period.end)
    }

    @Test fun recentMonthIsRollingThirtyDaysNotNextMonthOrCalendarMonth() {
        listOf("最近一个月餐饮", "近1个月餐饮", "过去30天餐饮", "最近３０天餐饮").forEach {
            assertRange(it, "2026-09-22", "2026-10-21")
        }
    }

    @Test fun lastMonthAndCurrentMonthAreDistinctFromRollingMonth() {
        assertRange("上个月", "2026-09-01", "2026-09-30")
        assertRange("本月", "2026-10-01", "2026-10-31")
        assertRange("上上月", "2026-08-01", "2026-08-31")
    }

    @Test fun localWeeksStartOnMondayAndRecentWeekIncludesToday() {
        assertRange("本周", "2026-10-19", "2026-10-25")
        assertRange("上周", "2026-10-12", "2026-10-18")
        assertRange("最近一周", "2026-10-15", "2026-10-21")
    }

    @Test fun datesAndExplicitRangesAreValidated() {
        assertRange("2026-09-22到2026-10-21", "2026-09-22", "2026-10-21")
        assertRange("2026年9月22日至10月21日", "2026-09-22", "2026-10-21")
        assertRange("从2026-09-22至今", "2026-09-22", "2026-10-21")
        assertRange("截至2026-09-22", null, "2026-09-22")
        assertNotNull(assistantQueryPeriod("2026-02-30", today).error)
        assertNotNull(assistantQueryPeriod("2026-10-22到2026-10-21", today).error)
    }

    @Test fun explicitMonthsAndYearsHandleCrossYearData() {
        assertRange("2025年12月", "2025-12-01", "2025-12-31")
        assertRange("2026-09", "2026-09-01", "2026-09-30")
        assertRange("去年9月", "2025-09-01", "2025-09-30")
        assertRange("今年", "2026-01-01", "2026-12-31")
        assertRange("去年", "2025-01-01", "2025-12-31")
        val january = assistantQueryPeriod("上个月", LocalDate.of(2026, 1, 1))
        assertEquals(LocalDate.of(2025, 12, 1), january.start)
    }

    @Test fun leapYearsAndEmptyDateQueriesStayPredictable() {
        val leap = assistantQueryPeriod("上个月", LocalDate.of(2024, 3, 10))
        assertEquals(LocalDate.of(2024, 2, 29), leap.end)
        assertRange("全部历史", null, "2026-10-21")
        assertFalse(assistantQueryPeriod("累计支出", today).explicit)
        assertNotNull(assistantQueryPeriod("最近0天", today).error)
        assertNotNull(assistantQueryPeriod("最近999999999999999999天", today).error)
    }

    @Test fun recentOrderQuestionsRemainAllHistoryQueries() {
        val period = assistantQueryPeriod("帮我寻找最近的高铁订单", today)
        assertNull(period.error)
        assertNull(period.start)
        assertEquals(today, period.end)
        assertEquals("最近记录", period.label)
    }

    @Test fun separatePeriodsAreNotSilentlyTreatedAsOneContinuousRange() {
        assertNotNull(assistantQueryPeriod("比较2026年1月和3月", today).error)
        assertNotNull(assistantQueryPeriod("2026-01-01与2026-03-01分别花多少", today).error)
        assertRange("2026年1月至3月", "2026-01-01", "2026-03-31")
    }

    @Test fun twoCalendarPeriodsWithTheSameDatesStillNeedTwoScopes() {
        val january = LocalDate.of(2026, 1, 2)
        val periods = assistantCalendarPeriods("本月和本年分别花了多少", january)
        val scope = AssistantQueryScope(
            january.withDayOfMonth(1), january, AssistantQueryFlow.EXPENSE, emptyList(), emptyList(),
            false, emptySet(), AssistantQueryOrder.RECENT, 20
        )
        assertNull(alignAssistantCalendarScopes(listOf(scope), periods))
        val aligned = requireNotNull(alignAssistantCalendarScopes(listOf(scope, scope), periods))
        assertEquals(listOf("本月", "本年"), aligned.map { it.periodLabel })
    }
}

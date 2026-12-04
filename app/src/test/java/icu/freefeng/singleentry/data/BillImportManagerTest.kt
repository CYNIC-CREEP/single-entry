package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class BillImportManagerTest {
    @Test
    fun parsesMarkdownDatesIncomeAndExpressions() {
        val text = """
            **7月1日（周三）**

            收入：昨日体育彩票+19.5

            - 键盘膜 9.87
            - 雪糕 5.4
            - 两个小西瓜 4
            - 体育彩票 30

            **7月2日（周四）**

            - 老乡鸡 21.04
            - 话费100
            - chatgpt中转站api 20
            - 螺蛳粉 13.8+12.8=26.6
            - 甜啦啦 6.2
        """.trimIndent()

        val preview = BillImportManager.parseText(text)

        assertEquals(10, preview.entries.size)
        assertEquals(19_50L, preview.entries.filter { it.type == EntryType.INCOME }.sumOf { it.amountCents })
        assertEquals(223_11L, preview.entries.filter { it.type == EntryType.EXPENSE }.sumOf { it.amountCents })
        assertEquals(26_60L, preview.entries.first { it.title == "螺蛳粉" }.amountCents)
        val apiExpense = preview.entries.first { "chatgpt" in it.title }
        assertTrue(apiExpense.category.startsWith("multi:subscriptions:"))
        assertEquals(listOf(apiExpense.category), apiExpense.multiLevelCategories)
        assertEquals("lottery", preview.entries.first { it.type == EntryType.INCOME }.incomeSource)
        val days = preview.entries.map {
            Instant.ofEpochMilli(it.timestamp).atZone(ZoneId.systemDefault()).dayOfMonth
        }.toSet()
        assertEquals(setOf(1, 2), days)
        assertTrue(preview.ignoredLines >= 0)
        assertEquals(false, preview.requiresDate)
    }

    @Test
    fun filtersTotalsAndRecognizesPlusIncomeAndTutoring() {
        val text = """
            收入：
            庄同学家教+160
            - 话费 100
            当日结余：+60
            当日合计：-20
            支出：
        """.trimIndent()

        val preview = BillImportManager.parseText(text)

        assertEquals(2, preview.entries.size)
        assertEquals(EntryType.INCOME, preview.entries.first { it.title.contains("庄同学") }.type)
        assertEquals("tutoring", preview.entries.first { it.type == EntryType.INCOME }.incomeSource)
        assertEquals(EntryType.EXPENSE, preview.entries.first { it.title == "话费" }.type)
        assertTrue(preview.requiresDate)
    }

    @Test
    fun importsCombinedMarkdownIncomeDetailsWithoutDailyTotal() {
        val preview = BillImportManager.parseText(
            """
                **2月1日 (周日)**
                **收入：+232.00 (卖书 60/周瑞帮忙付梯子费 12/庄同学家教 160)**
                **支出：**
                - 淡奶油 30.9
                **当日合计：+201.10**
            """.trimIndent(),
            "账单.md"
        )

        assertEquals(4, preview.entries.size)
        assertEquals(232_00L, preview.entries.filter { it.type == EntryType.INCOME }.sumOf { it.amountCents })
        assertEquals(30_90L, preview.entries.filter { it.type == EntryType.EXPENSE }.sumOf { it.amountCents })
        assertTrue(preview.entries.none { "合计" in it.title })
    }

    @Test
    fun yearlessFutureDateIsResolvedToPreviousYearAndFlaggedForConfirmation() {
        val preview = BillImportManager.parseText(
            "12月1日\n食堂晚餐 10.9",
            today = LocalDate.of(2026, 8, 1)
        )

        val importedDate = Instant.ofEpochMilli(preview.entries.single().timestamp)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        assertEquals(LocalDate.of(2025, 12, 1), importedDate)
        assertEquals(listOf(LocalDate.of(2025, 12, 1)), preview.inferredPreviousYearDates)
    }

    @Test
    fun explicitFutureYearRemainsExplicitAndDoesNotNeedPreviousYearConfirmation() {
        val preview = BillImportManager.parseText(
            "2027年12月1日\n考试报名 100",
            today = LocalDate.of(2026, 8, 1)
        )

        val importedDate = Instant.ofEpochMilli(preview.entries.single().timestamp)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        assertEquals(LocalDate.of(2027, 12, 1), importedDate)
        assertTrue(preview.inferredPreviousYearDates.isEmpty())
    }
}

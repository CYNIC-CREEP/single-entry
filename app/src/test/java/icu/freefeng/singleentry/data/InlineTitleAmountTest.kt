package icu.freefeng.singleentry.data

import org.junit.Assert.*
import org.junit.Test

class InlineTitleAmountTest {
    @Test fun splitsTheScreenshotExampleWithoutChangingTheOriginalSuggestion() {
        val result = findInlineTitleAmount("蛋炒饭9.99")!!
        assertEquals("蛋炒饭9.99", result.sourceTitle)
        assertEquals("蛋炒饭", result.title)
        assertEquals("9.99", result.amountText)
        assertEquals(999L, result.amountCents)
    }

    @Test fun supportsWholeYuanAndIncomeTitles() {
        listOf("午餐12" to 1200L, "工资3000" to 300000L, "退款0.01" to 1L).forEach { (raw, cents) ->
            assertEquals(raw, cents, findInlineTitleAmount(raw)?.amountCents)
        }
    }

    @Test fun supportsSpacesAndExplicitRmbWithoutEatingTheName() {
        listOf("奶茶 6.50", "奶茶￥6.50", "奶茶 ¥ 6.50元", "奶茶6.50块钱", "奶茶6.50 CNY").forEach { raw ->
            val result = findInlineTitleAmount(raw)!!
            assertEquals(raw, "奶茶", result.title)
            assertEquals(raw, "6.50", result.amountText)
            assertEquals(raw, 650L, result.amountCents)
        }
    }

    @Test fun normalizesOnlyTheMoneyTokenAndKeepsFullWidthName() {
        val result = findInlineTitleAmount("Ａ店奶茶９．９９")!!
        assertEquals("Ａ店奶茶", result.title)
        assertEquals("9.99", result.amountText)
        assertEquals(999L, result.amountCents)
    }

    @Test fun supportsProperGroupingAndTheEditorAmountLimit() {
        assertEquals("1234.50", findInlineTitleAmount("房租1,234.50元")?.amountText)
        assertEquals(9_999_999_999L, findInlineTitleAmount("支出99,999,999.99")?.amountCents)
        listOf("支出100000000", "房租1,23.50", "房租1,,234.50", "房租1,2345.50").forEach { raw ->
            assertNull(raw, findInlineTitleAmount(raw))
        }
    }

    @Test fun rejectsMissingNamesAndZeroOrNegativeAmounts() {
        listOf("9.99", "￥9.99", " 12元", "123 12", "午饭0", "午饭0.00", "退款-9.99", "退款 - 9.99", "退款−9.99").forEach { raw ->
            assertNull(raw, findInlineTitleAmount(raw))
        }
    }

    @Test fun neverRoundsOrExtractsAPartOfMalformedMoney() {
        listOf("奶茶9.999", "奶茶9.", "奶茶.99", "奶茶1.2.3", "奶茶9,99", "奶茶12..50").forEach { raw ->
            assertNull(raw, findInlineTitleAmount(raw))
        }
    }

    @Test fun leavesObviousIdentifiersQuantitiesDatesAndPhonesUntouched() {
        listOf("iPhone15", "GPT4.1", "维生素B12", "鸡蛋6个", "牛奶250ml", "午餐2份", "日期2026-10-17", "时间12:30", "电话13812345678").forEach { raw ->
            assertNull(raw, findInlineTitleAmount(raw))
        }
    }

    @Test fun supportsNumberedNamesWhenThePriceIsSeparatedOrMarked() {
        listOf("便利店711 12.50" to "便利店711", "iPhone15￥6999" to "iPhone15", "GPT4.1 20元" to "GPT4.1").forEach { (raw, title) ->
            assertEquals(raw, title, findInlineTitleAmount(raw)?.title)
        }
    }

    @Test fun neverAssumesOtherCurrenciesAreRmb() {
        listOf("奶茶$9.99", "奶茶€9.99", "奶茶£9.99", "奶茶9.99美元").forEach { raw ->
            assertNull(raw, findInlineTitleAmount(raw))
        }
    }

    @Test fun onlyDifferentPopulatedAmountsRequireReplacementConfirmation() {
        val candidate = findInlineTitleAmount("蛋炒饭9.99")!!
        listOf("", " ", "9.99", "09.99").forEach { current ->
            assertFalse(current, inlineAmountNeedsConfirmation(current, candidate))
        }
        listOf("10", "0", "9.9", "9.999", "invalid").forEach { current ->
            assertTrue(current, inlineAmountNeedsConfirmation(current, candidate))
        }
    }
}

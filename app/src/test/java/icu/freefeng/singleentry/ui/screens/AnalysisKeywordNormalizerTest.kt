package icu.freefeng.singleentry.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class AnalysisKeywordNormalizerTest {
    @Test
    fun apiExpensesFromDifferentProvidersAreMerged() {
        assertEquals("API", normalizedExpenseKeyword("xiaomi mimo api"))
        assertEquals("API", normalizedExpenseKeyword("ChatGPT API"))
    }

    @Test
    fun commonMealNamesAreMergedWithoutFlatteningUnrelatedTitles() {
        assertEquals("炒饭", normalizedExpenseKeyword("老乡鸡蛋炒饭"))
        assertEquals("炒饭", normalizedExpenseKeyword("老乡鸡扬州炒饭"))
        assertEquals("面", normalizedExpenseKeyword("兰州牛肉面"))
        assertEquals("食堂", normalizedExpenseKeyword("安师大食堂晚饭"))
        assertEquals("键盘膜", normalizedExpenseKeyword("键盘膜"))
    }
}

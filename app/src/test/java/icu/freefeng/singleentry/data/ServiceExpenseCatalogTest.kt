package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ServiceExpenseCatalogTest {
    @Test
    fun newAndExpandedLabelsRecognizeSpecificPurchases() {
        val expected = mapOf(
            "飞机行李托运费" to "travel:行李托运",
            "滴滴代驾" to "travel:代驾",
            "彩超检查费" to "health:检查检验",
            "住院床位费" to "health:住院费",
            "搬家运费" to "housing:搬家费",
            "房屋装修款" to "housing:装修费",
            "给妈妈的母亲节礼物" to "social:节日礼物",
            "羽毛球馆订场" to "entertainment:运动场地费",
            "足球比赛门票" to "entertainment:赛事门票",
            "学校学期学费" to "study:学费",
            "猫咪消炎药" to "pets:宠物用药",
            "买一个仓鼠笼" to "pets:笼具",
            "护照办理费" to "misc:办证费",
            "信用卡分期手续费" to "finance:银行手续费",
            "听书会员" to "subscriptions:图书订阅"
        )
        expected.forEach { (text, id) ->
            assertEquals(text, listOf("multi:$id"), classifyMultiExpenseLeaves(text))
        }
    }

    @Test
    fun serviceAliasesPreserveNearbyCategoriesAndIndependentExpenses() {
        val existing = mapOf(
            "顺丰快递寄行李" to "misc:快递运费",
            "ETC充值" to "travel:ETC",
            "ETC高速费" to "travel:过路费",
            "入职体检" to "health:体检",
            "猫咪验血" to "pets:看病",
            "医院开消炎药" to "health:药物",
            "英语四级报名" to "study:报名费",
            "信用卡分期利息" to "finance:利息支出",
            "番茄小说会员" to "subscriptions:图书订阅"
        )
        existing.forEach { (text, id) ->
            assertEquals(text, "multi:$id", classifyMultiExpense(text))
        }
        assertEquals(
            setOf("multi:health:药物", "multi:pets:宠物用药"),
            classifyMultiExpenseLeaves("宠物药膏、感冒药").toSet()
        )
        assertTrue("multi:study:小说" !in classifyMultiExpenseLeaves("有声小说会员"))
    }

    @Test
    fun knownServicesAlsoResolveInSingleLevelCategoryMode() {
        val expected = mapOf(
            "行李托运费" to "transport",
            "住院床位费" to "medical",
            "搬家运费" to "housing",
            "学校学费" to "study",
            "猫咪消炎药" to "pet"
        )
        expected.forEach { (text, category) ->
            assertEquals(text, category, EntryClassifier.classifyExpense(text))
        }
    }
}

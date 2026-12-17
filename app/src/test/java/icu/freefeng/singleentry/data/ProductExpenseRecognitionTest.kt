package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ProductExpenseRecognitionTest {
    @Test
    fun electricBlanketsAreAppliancesAndOrdinaryBlanketsRemainSeparate() {
        for (title in listOf("家用电热毯", "双人电暖毯", "电褥子", "单人电热褥", "电热被", "电加热毯")) {
            assertEquals(title, listOf("multi:appliances:电热毯"), classifyMultiExpenseLeaves(title))
            assertEquals(title, "appliance", EntryClassifier.classifyExpense(title))
        }
        assertFalse("multi:appliances:电热毯" in classifyMultiExpenseLeaves("普通毛毯"))
    }

    @Test
    fun newItemsAndExistingStationeryUseConcreteLabels() {
        val purchases = mapOf(
            "负离子吹风机" to "multi:appliances:吹风机",
            "电热水壶" to "multi:appliances:热水壶",
            "床上折叠桌" to "multi:appliances:床上桌",
            "无钢圈内衣" to "multi:fashion:内衣",
            "运动鞋带" to "multi:fashion:鞋带",
            "增高鞋垫" to "multi:fashion:鞋垫",
            "秋衣" to "multi:fashion:秋衣",
            "秋裤" to "multi:fashion:秋裤",
            "帆布托特包" to "multi:fashion:帆布包",
            "可冲散湿厕纸" to "multi:home_daily:湿厕纸",
            "钥匙圈" to "multi:home_daily:钥匙扣",
            "磁吸黑板擦" to "multi:study:黑板擦",
            "彩色无尘粉笔" to "multi:study:粉笔",
            "粉笔保护套" to "multi:study:粉笔套",
            "电子手写板" to "multi:digital:手写板",
            "数位绘画板" to "multi:digital:手写板",
            "封箱胶布" to "multi:home_daily:胶带"
        )
        purchases.forEach { (title, id) -> assertEquals(title, listOf(id), classifyMultiExpenseLeaves(title)) }
        assertEquals(
            setOf("multi:fashion:秋衣", "multi:fashion:秋裤"),
            classifyMultiExpenseLeaves("秋衣秋裤套装").toSet()
        )
        assertFalse("multi:fashion:内衣" in classifyMultiExpenseLeaves("内衣洗衣液"))
        assertFalse("multi:home_daily:胶带" in classifyMultiExpenseLeaves("透明胶带"))
        assertEquals("appliance", EntryClassifier.classifyExpense("负离子吹风机"))
    }

    @Test
    fun examinationFeesAndDistinctSpicyMealsUseExpectedLeaves() {
        listOf("教资面试", "教资笔试", "教师资格证面试", "事业编面试费用", "国考笔试费用", "考试报名费用").forEach { title ->
            assertEquals(title, "multi:study:报名费", classifyMultiExpense(title))
            assertEquals(title, "exam_registration", EntryClassifier.classifyExpense(title))
        }
        assertFalse("multi:study:报名费" in classifyMultiExpenseLeaves("面试西装"))
        assertFalse("multi:study:报名费" in classifyMultiExpenseLeaves("教资面试课程"))
        listOf("麻辣烫", "麻辣拌", "麻辣香锅").forEach { dish ->
            assertEquals("multi:meals:$dish", classifyMultiExpense("晚饭${dish}"))
            assertEquals("meal", EntryClassifier.classifyExpense(dish))
        }
    }

    @Test
    fun snackProductsFromRetailCatalogsResolveToDistinctConcreteLabels() {
        val products = mapOf(
            "大黄米锅巴" to "锅巴", "十蔬米饼" to "米饼", "虾条豆果" to "虾条",
            "双汇王中王火腿肠" to "火腿肠", "麻辣王子地道辣条" to "辣条", "卫龙大面筋" to "辣条",
            "卫龙亲嘴烧" to "辣条", "香辣素毛肚" to "素毛肚", "卫龙魔芋爽（香辣素毛肚）" to "素毛肚",
            "卫龙魔芋爽" to "魔芋零食", "魔芋丝" to "魔芋零食", "鳕鱼豆腐" to "鱼豆腐",
            "风吃海带" to "海带零食", "香辣鳀鱼" to "小鱼干", "风琴猪肉脯" to "猪肉脯",
            "风干牛肉" to "牛肉干", "无骨鸡爪" to "鸡爪", "泡椒凤爪" to "凤爪", "卤鸭脖" to "鸭脖",
            "葡萄干" to "果干", "西梅干" to "蜜饯", "QQ糖" to "软糖", "吸吸果冻" to "果冻",
            "手撕蟹柳" to "蟹味棒", "果丹皮" to "山楂片", "夹心威化饼干" to "威化"
        )
        products.forEach { (title, label) ->
            assertEquals(title, listOf("multi:groceries:$label"), classifyMultiExpenseLeaves(title))
        }
        assertEquals("junk_food", EntryClassifier.classifyExpense("卫龙大面筋"))
        assertEquals("snack", EntryClassifier.classifyExpense("风琴猪肉脯"))
    }

    @Test
    fun packagedChickenDoesNotConsumeSeparateFreshOrCookedWings() {
        for (brand in listOf("佤味", "瓦味")) {
            for (product in listOf("鸡爪", "鸡翅尖", "香辣鸡翅尖", "鸡翅")) {
                val title = brand + product
                val label = if (product == "鸡爪") "鸡爪" else "鸡翅"
                assertEquals(title, listOf("multi:groceries:$label"), classifyMultiExpenseLeaves(title))
                assertEquals(title, "snack", EntryClassifier.classifyExpense(title))
            }
        }
        assertEquals(listOf("multi:groceries:鸡翅"), classifyMultiExpenseLeaves("鸡翅"))
        assertEquals("snack", EntryClassifier.classifyExpense("鸡翅"))
        assertEquals(listOf("multi:fresh:鲜鸡翅"), classifyMultiExpenseLeaves("鲜鸡翅"))
        assertEquals(listOf("multi:groceries:鸡翅"), classifyMultiExpenseLeaves("即食鸡翅尖"))
        assertEquals(setOf("multi:groceries:鸡翅", "multi:fresh:鲜鸡翅"),
            classifyMultiExpenseLeaves("佤味鸡翅尖、冷冻鸡翅").toSet())
        assertEquals(setOf("multi:groceries:鸡翅", "multi:meals:炸鸡"),
            classifyMultiExpenseLeaves("瓦味鸡翅尖、炸鸡翅").toSet())
    }

    @Test
    fun specificSnacksDoNotTurnTheirIngredientsOrFlavorsIntoOtherTags() {
        assertEquals(listOf("multi:groceries:米饼"), classifyMultiExpenseLeaves("海苔米饼"))
        assertEquals(listOf("multi:groceries:卤蛋"), classifyMultiExpenseLeaves("卤味鸡蛋"))
        assertEquals(
            setOf("multi:groceries:素毛肚", "multi:groceries:魔芋零食"),
            classifyMultiExpenseLeaves("素毛肚和魔芋爽").toSet()
        )
        assertFalse("multi:groceries:软糖" in classifyMultiExpenseLeaves("维生素软糖"))
        assertEquals("health_supplement", EntryClassifier.classifyExpense("维生素软糖"))
    }
}

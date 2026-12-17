package icu.freefeng.singleentry.data

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class AssistantMerchantQueryTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val today = LocalDate.of(2026, 12, 3)
    private val now = time(today)

    private fun time(day: LocalDate): Long = day.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun restaurantLookupCombinesRecordedPlacesRecognizedTitlesAndMealTags() {
        val merchants = AssistantMerchantIndex(listOf(
            Place(7, "绍兴香满楼", PlaceKind.RESTAURANT, aliases = listOf("私用别名")),
            Place(8, "附近鲜生", PlaceKind.SUPERMARKET),
        ))
        val rows = listOf(
            LedgerEntry(id = 1, title = "老乡鸡卤肉饭", amountCents = 2500, category = "other", timestamp = now),
            LedgerEntry(id = 2, title = "不发送的具体标题", amountCents = 3600, placeId = 7, timestamp = now),
            LedgerEntry(id = 3, title = "午饭", amountCents = 2800, multiLevelCategories = listOf("multi:meals:炒饭"), timestamp = now),
            LedgerEntry(id = 4, title = "盒饭", amountCents = 1600, category = "meal", placeId = 8, timestamp = now),
            LedgerEntry(id = 5, title = "瑞幸咖啡", amountCents = 1400, timestamp = now),
            LedgerEntry(id = 6, title = "肯德基", amountCents = 3400, timestamp = time(today.minusDays(31))),
            LedgerEntry(id = 7, title = "私用出纳", amountCents = 1800, category = "other", note = "餐厅 饭店 老乡鸡", timestamp = now),
        )
        val search = requireNotNull(buildAssistantMerchantSearch("最近去哪几家餐厅吃饭", null, today, merchants))
        val result = runAssistantLedgerTool(search.scopes, rows, now, zone, search.nameIntent, merchants)
        assertEquals(today.minusDays(29), search.scopes.single().start)
        assertEquals(listOf(3L, 2L, 1L), result.evidence.single().entries.map { it.id })
        assertEquals("支出 ¥89.00（3 笔）", result.evidence.single().summary)

        val names = JSONArray(result.nameFacts.substringAfterLast('\n')).getJSONObject(0)
        assertEquals("绍兴香满楼", names.getJSONArray("已记店铺").getJSONObject(0).getString("名称"))
        assertEquals("老乡鸡", names.getJSONArray("从账目标题识别的店铺").getJSONObject(0).getString("名称"))
        listOf("不发送的具体标题", "私用别名", "附近鲜生", "瑞幸咖啡", "午饭").forEach { raw ->
            assertFalse(raw, (result.nameFacts + result.facts).contains(raw))
        }
    }

    @Test
    fun confirmationKeepsPreviousDatesAndExactStoreBranch() {
        val merchants = AssistantMerchantIndex(emptyList())
        val search = requireNotNull(buildAssistantMerchantSearch("那老乡鸡呢？", "上个月去过哪些餐厅？", today, merchants))
        val scope = search.scopes.single()
        assertEquals(LocalDate.of(2026, 11, 1), scope.start)
        assertEquals(LocalDate.of(2026, 11, 30), scope.end)
        assertEquals(AssistantQueryFilter(AssistantFilterKind.MERCHANT, "老乡鸡", "老乡鸡"), scope.include.single())
        val specificListing = buildAssistantMerchantSearch("绿茶餐厅吃过哪些菜？", null, today, merchants)
        assertEquals(AssistantFilterKind.MERCHANT, specificListing?.scopes?.single()?.include?.single()?.kind)
        assertNull(buildAssistantMerchantSearch("对比老乡鸡和绿茶餐厅花了多少钱", null, today, merchants))
        assertNull(buildAssistantMerchantSearch("老乡鸡是不是安徽品牌", null, today, merchants))
        assertNull(buildAssistantMerchantSearch("最近吃了几次老乡鸡的香菇鸡汤", null, today, merchants))
    }

    @Test
    fun merchantDiningCountsMealsWhileShopSpendingAlsoIncludesMembership() {
        val merchants = AssistantMerchantIndex(listOf(Place(7, "老乡鸡", PlaceKind.RESTAURANT)))
        val rows = listOf(
            LedgerEntry(id = 1, title = "家常餐", amountCents = 51920, category = "multi:meals:家常餐", placeId = 7, timestamp = now),
            LedgerEntry(id = 2, title = "老乡鸡会员", amountCents = 2100, category = "multi:subscriptions:其他会员", timestamp = now),
            LedgerEntry(id = 3, title = "线下刷卡", amountCents = 1200, category = "other", placeId = 7, timestamp = now),
        )
        val meals = requireNotNull(buildAssistantMerchantSearch("最近吃了几次老乡鸡呀", null, today, merchants))
        assertTrue(meals.scopes.single().merchantDiningOnly)
        val mealResult = runAssistantLedgerTool(meals.scopes, rows, now, zone, merchants = merchants)
        assertEquals(listOf(3L, 1L), mealResult.evidence.single().entries.map { it.id })
        assertEquals("支出 ¥531.20（2 笔）", mealResult.evidence.single().summary)
        assertTrue("老乡鸡" in mealResult.totalsReply)
        assertTrue("2 笔餐饮" in mealResult.modelTotalsReply)
        assertFalse("老乡鸡" in mealResult.modelTotalsReply)
        val mealFacts = JSONObject(mealResult.facts.substringAfterLast('\n')).getJSONArray("结果").getJSONObject(0)
        assertEquals("近30天", mealFacts.getString("时段"))
        assertTrue("餐饮" in mealFacts.getString("筛选范围"))
        assertFalse("老乡鸡" in mealFacts.getString("筛选范围"))

        val spending = requireNotNull(buildAssistantMerchantSearch("最近在老乡鸡花了多少钱", null, today, merchants))
        assertFalse(spending.scopes.single().merchantDiningOnly)
        val spendingResult = runAssistantLedgerTool(spending.scopes, rows, now, zone, merchants = merchants)
        assertEquals("支出 ¥552.20（3 笔）", spendingResult.evidence.single().summary)
    }

    @Test
    fun modelLiteralRestaurantFilterIsUpgradedToSemanticFilter() {
        val raw = """{"action":"query","scopes":[{"start":null,"end":null,"flow":"expense","include":[{"kind":"keyword","value":"餐厅"}],"exclude":[],"matchAll":false,"order":"recent","limit":10}]}"""
        val plan = parseAssistantQueryPlan(raw, today, "最近有什么餐厅") as AssistantQueryPlan.Search
        assertEquals(AssistantFilterKind.PLACE_KIND, plan.scopes.single().include.single().kind)
        assertNotNull(assistantLedgerNameIntent("最近去过哪些餐厅"))
        assertNull(parseAssistantQueryPlan(raw, today, "看看餐具的记录"))
    }
}

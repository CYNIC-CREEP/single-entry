package icu.freefeng.singleentry.data

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class Beta7CategoryAndCommunityTest {
    @Test
    fun distinguishesSubscriptionsFromOneTimePurchasesAndPerUseCosts() {
        val titles = mapOf(
            "ChatGPT Plus续费" to "subscriptions:AI订阅",
            "Gemini Advanced续费" to "subscriptions:AI订阅",
            "ChatGPT API Token支出" to "subscriptions:API调用",
            "Xbox Game Pass年费" to "subscriptions:游戏订阅",
            "游戏通行证" to "subscriptions:游戏月卡",
            "Steam买断版游戏" to "entertainment:买断游戏",
            "购买电脑笔记软件 Typora" to "subscriptions:软件买断",
            "GitHub Copilot月费" to "subscriptions:开发订阅",
            "财新会员续费" to "subscriptions:新闻订阅",
            "粉笔公考会员" to "subscriptions:学习会员",
            "淘宝88VIP" to "subscriptions:购物会员",
            "企业邮箱续费" to "subscriptions:邮箱会员",
            "VPN续费" to "subscriptions:网络服务",
            "1Password订阅" to "subscriptions:安全软件",
            "DIY拼豆套装" to "entertainment:手工",
        )
        titles.forEach { (query, category) ->
            assertEquals(query, "multi:$category", classifyMultiExpense(query))
        }
        assertEquals(listOf("multi:subscriptions:API调用"), classifyMultiExpenseLeaves("ChatGPT API Token支出"))
        assertEquals(listOf("multi:subscriptions:API调用"), classifyMultiExpenseLeaves("chatgpt中转站api"))
        assertEquals(setOf("multi:subscriptions:AI订阅", "multi:subscriptions:API调用"),
            matchingExpenseLeaves("ChatGPT Plus续费、ChatGPT 中转站 API").toSet())
        assertEquals(listOf("multi:entertainment:买断游戏"), classifyMultiExpenseLeaves("Steam买断版游戏"))
        assertEquals(listOf("multi:entertainment:手工"), classifyMultiExpenseLeaves("DIY拼豆套装"))
        assertEquals("fun", EntryClassifier.classifyExpense("DIY拼豆套装"))
    }

    @Test
    fun olderAiSubscriptionIdsStillResolveAndDeduplicateInSavedEntries() {
        val old = "multi:subscriptions:GPT订阅"
        val current = "multi:subscriptions:AI订阅"
        assertEquals(current, multiExpenseItemOf(old)?.id)
        val existing = LedgerEntry(
            title = "previous subscription", amountCents = 300, category = old,
            multiLevelCategory = old, multiLevelCategories = listOf(old, current, "multi:subscriptions:API调用")
        )
        val normalized = existing.withCurrentMultiExpenseCategories()
        assertEquals(current, normalized.category)
        assertEquals(current, normalized.multiLevelCategory)
        assertEquals(listOf(current, "multi:subscriptions:API调用"), normalized.multiLevelCategories)
        val identified = LedgerEntry(title = "market purchase", amountCents = 200, category = "shopping")
        assertSame(identified, identified.withCurrentMultiExpenseCategories())
    }

    @Test
    fun reviewedPublicCloudEntriesWorkFromTheBundledCatalog() {
        assertEquals("multi:drinks:果茶", classifyMultiExpense("蜜雪冰城棒打鲜橙"))
        assertEquals("multi:travel:共享电车", classifyMultiExpense("美团共享电动车"))
        assertTrue(PlaceCatalog.isBuiltIn("来优品", PlaceKind.SUPERMARKET))
        assertTrue(PlaceCatalog.isBuiltIn("郭淑芬火锅", PlaceKind.RESTAURANT))
    }

    @Test
    fun retriesReuseTheSameMinimalUploadAndDoNotSerializeRawNotes() {
        val record = TagCorrectionRecord("local-entry-id", "expense", "  洋芋  ", "private note",
            listOf("other"), listOf("multi:fresh:土豆"), 4141)
        val other = record.copy(id = "different-entry-id", note = "unrelated", correctedAt = 5000)
        val rejected = listOf(
            record.copy(title = "验证码 987654"), record.copy(title = "15555555555"),
            record.copy(afterCategories = listOf("multi:fresh:土豆", "multi:meals:粥")),
            record.copy(afterCategories = listOf("multi:fresh:made-up"))
        )
        assertTrue(rejected.all { it.toAliasSuggestion() == null })
        val upload = buildTagAliasUpload(listOf(record, other) + rejected)
        val retry = buildTagAliasUpload(listOf(other, record))
        assertEquals(retry.fileName, upload.fileName)
        assertArrayEquals(retry.bytes, upload.bytes)
        val body = upload.bytes.toString(Charsets.UTF_8)
        val candidates = JSONObject(body).getJSONArray("suggestions")
        assertEquals(1, candidates.length())
        assertEquals("洋芋", candidates.getJSONObject(0).getString("keyword"))
        assertEquals("multi:fresh:土豆", candidates.getJSONObject(0).getString("categoryId"))
        listOf("private note", "local-entry-id", "4141", "beforeCategories", "15555555555").forEach {
            assertFalse(body.contains(it))
        }
    }

    @Test
    fun placeCloudUsesTheAccountScopedDirectoryAndHandlesMultiplePages() {
        val example = CatalogPlace("示例买菜", PlaceKind.SUPERMARKET)
        val leaf = encodeCatalogPlaceFileName(example)
        val same = decodeCatalogPlaceFileName(leaf)
        assertEquals(example.name, same?.name)
        assertEquals(example.kind, same?.kind)
        assertNull(decodeCatalogPlaceFileName(leaf + "/x"))
        assertNull(shareableCatalogPlace(Place(name = "我家", kind = PlaceKind.RESTAURANT)))

        var listed = 0
        var written = 0
        val client = CloudSubmissionClient { verb, url, headers, bytes ->
            when {
                url.endsWith("/api/auth/login") -> CloudReply(200, """{"code":200,"data":{"token":"test-session"}}""")
                url.endsWith("/api/fs/list") -> {
                    assertEquals("test-session", headers["Authorization"])
                    val payload = JSONObject(requireNotNull(bytes).toString(Charsets.UTF_8))
                    assertEquals(CLOUD_PLACE_DIR, payload.getString("path"))
                    assertEquals(++listed, payload.getInt("page"))
                    val rows = JSONArray()
                    if (listed == 1) {
                        repeat(payload.getInt("per_page") - 1) { rows.put(JSONObject().put("name", "example-$it")) }
                        rows.put(JSONObject().put("is_dir", true).put("name", "folder"))
                    } else {
                        rows.put(JSONObject().put("name", leaf))
                    }
                    CloudReply(200, JSONObject().put("code", 200).put("data", JSONObject().put("content", rows)).toString())
                }
                else -> {
                    assertEquals("PUT", verb)
                    assertEquals("test-session", headers["Authorization"])
                    assertEquals("/single%20entry/cloud/place_catalog/$leaf", headers["File-Path"])
                    written++
                    CloudReply(200, """{"code":200}""")
                }
            }
        }
        val files = client.listPlaceCatalogFiles()
        assertEquals(2, listed)
        assertEquals(listOf(same), files.mapNotNull(::decodeCatalogPlaceFileName))
        client.upload("$CLOUD_PLACE_DIR/$leaf", byteArrayOf(1), "application/json")
        assertTrue(runCatching { client.upload("$CLOUD_PLACE_DIR/../$leaf", byteArrayOf(), "application/json") }.isFailure)
        assertEquals(1, written)
    }
}

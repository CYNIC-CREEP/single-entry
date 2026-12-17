package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaceRecognizerTest {
    @Test
    fun placeProposalRequiresTheSameExpenseAndAnUnchangedPlace() {
        val entry = LedgerEntry(id = 12L, title = "老乡鸡", amountCents = 2600L)
        val proposal = PlaceRecognitionProposal(entry, RecognizedPlace(8L, entry.title))
        val places = mapOf(8L to entry.title)
        assertTrue(proposal.canApplyTo(entry, places) { false })
        assertFalse(proposal.canApplyTo(entry, places) { it == entry.id })
        assertFalse(proposal.canApplyTo(entry, emptyMap()) { false })
        assertFalse(proposal.canApplyTo(entry, mapOf(8L to "新店名")) { false })
        listOf(
            null,
            entry.copy(note = "刚改的备注"),
            entry.copy(title = "午餐"),
            entry.copy(amountCents = 2500),
            entry.copy(category = "multi:meals:快餐"),
            entry.copy(placeId = 99, placeName = "别家分店"),
            entry.copy(type = EntryType.INCOME)
        ).forEach { saved -> assertFalse(proposal.canApplyTo(saved, places) { false }) }
    }

    @Test
    fun builtInPlaceOnlyFillsAnUnmarkedExpense() {
        val entry = LedgerEntry(id = 3L, title = "KFC", amountCents = 2200L)
        val match = requireNotNull(PlaceRecognizer.recognize(entry.title, emptyList()))
        fun accepts(source: LedgerEntry) =
            PlaceRecognitionProposal(source, match).canApplyTo(source, emptyMap()) { false }
        assertNull(match.id)
        assertTrue(accepts(entry))
        assertFalse(accepts(entry.copy(placeName = "另一家店")))
        assertFalse(accepts(entry.copy(placeId = 2)))
        assertFalse(accepts(entry.copy(type = EntryType.NOTE)))
    }

    @Test
    fun aldiAliasesFindOneSupermarketAndHonorTheSavedPlace() {
        val store = Place(81, "奥乐齐超市", PlaceKind.SUPERMARKET)
        val kind = store.kind
        for (name in listOf("奥乐齐", "奥乐齐超市", "ALDI", "aldi", "奥乐齐ALDI", "ALDI奥乐齐")) {
            assertEquals(store.name, canonicalPlaceName(name, kind))
            assertEquals(kind, inferPlaceKind(name))
            assertEquals(store.name, PlaceCatalog.search(name, kind).single().name)
            assertEquals(RecognizedPlace(null, store.name, kind), PlaceRecognizer.recognize("$name 购物", emptyList()))
            assertEquals(RecognizedPlace(store.id, store.name, kind), PlaceRecognizer.recognize("$name 购物", listOf(store)))
        }
        val old = store.copy(name = "ALDI奥乐齐")
        assertEquals(old.id, PlaceRecognizer.recognize("奥乐齐 12.00", listOf(old))?.id)
        val branch = store.copy(id = 82, name = "奥乐齐徐汇店")
        assertEquals(branch.id, PlaceRecognizer.recognize("奥乐齐徐汇店买水果", listOf(store, branch))?.id)
    }

    @Test
    fun recognizesCommonAliasesAndKeepsCurrencyDigitsOutOfTheWay() {
        assertEquals("老乡鸡", PlaceRecognizer.recognize("老乡鸡20", emptyList())?.name)
        assertEquals("肯德基", PlaceRecognizer.recognize("KFC 29.9", emptyList())?.name)
        assertEquals("必胜客", PlaceRecognizer.recognize("pizzahut双人餐88", emptyList())?.name)
        assertEquals("麦当劳", PlaceRecognizer.recognize("麦当劳 12", emptyList())?.name)
        assertEquals("流浪泡泡烤肉", PlaceRecognizer.recognize("流浪泡泡烤肉 128", emptyList())?.name)
    }

    @Test
    fun prefersPreciseSavedBranchName() {
        val saved = listOf(Place(8, "老乡鸡（阜阳万达店）", PlaceKind.RESTAURANT))
        val match = PlaceRecognizer.recognize("老乡鸡午饭20", saved)
        assertEquals(8L, match?.id)
        assertEquals("老乡鸡（阜阳万达店）", match?.name)
    }

    @Test
    fun userAliasesRecognizeSavedPlaceAndPreserveItsKind() {
        val saved = listOf(
            Place(
                id = 12,
                name = "肯德基颍州店",
                kind = PlaceKind.RESTAURANT,
                aliases = listOf("KFC", "开封菜")
            )
        )
        val match = PlaceRecognizer.recognize("开封菜午餐 35", saved)
        assertEquals(12L, match?.id)
        assertEquals("肯德基颍州店", match?.name)
        assertEquals(PlaceKind.RESTAURANT, match?.kind)
    }

    @Test
    fun leavesUnrelatedTitlesUnmarked() {
        assertNull(PlaceRecognizer.recognize("打印资料 4.5", emptyList()))
    }
}

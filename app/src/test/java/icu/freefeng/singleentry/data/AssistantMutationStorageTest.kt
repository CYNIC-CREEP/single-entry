package icu.freefeng.singleentry.data

import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AssistantMutationStorageTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val first = LedgerEntry(
        id = 8L, title = "高铁", amountCents = 12000L, category = "multi:travel:高铁票",
        timestamp = Instant.parse("2026-12-17T15:59:00Z").toEpochMilli(),
        routeOrigin = "上海", routeDestination = "杭州", note = "出差"
    ).withMultiExpenseTags()
    private val second = first.copy(id = 9L, amountCents = 8000L)
    private val note = LedgerEntry(
        id = 10L, title = "周记", amountCents = 0L, type = EntryType.NOTE,
        category = "note", timestamp = first.timestamp
    )

    @Test fun onlyOneChangePerMatchingRowAndNoImplicitUpsert() {
        val update = AssistantChange(first, first.copy(amountCents = 1000L))
        val remove = AssistantChange(second, null)
        val proposed = listOf(
            AssistantChange(first.copy(routeDestination = "南京"), null),
            AssistantChange(first, first.copy(id = second.id)),
            AssistantChange(first, first.copy(note = " 出差 ")),
            AssistantChange(null, first),
            AssistantChange(note, null),
            update, update, AssistantChange(first, null), remove
        )
        assertEquals(listOf(update, remove), planAssistantWrites(proposed, listOf(first, second), emptyList()))
    }

    @Test fun newRowsCanRepeatAndTheirStoredFormUsesCurrentCategoryIds() {
        val add = AssistantChange(null, LedgerEntry(
            title = "  高铁  ", amountCents = 3200L, category = "multi:travel:高铁票", timestamp = first.timestamp,
            note = "  出差 ", routeOrigin = " 上海 ", routeDestination = " "
        ))
        val expected = AssistantChange(null, first.copy(id = 0L, amountCents = 3200L, routeDestination = null))
        val invalid = listOf(first.copy(id = 0, title = " "), first.copy(id = 0, amountCents = 0L),
            note.copy(id = 0, amountCents = 10L)).map { AssistantChange(null, it) }
        assertEquals(listOf(expected, expected),
            planAssistantWrites(invalid + listOf(add, add), listOf(first), emptyList()))
    }

    @Test fun dayConflictsIncludeExistingNotesAndPriorWritesInTheSameBatch() {
        val edit = AssistantChange(note, note.copy(title = "今日随笔"))
        val later = note.copy(id = 0L, timestamp = note.timestamp + 60_000L)
        val tomorrow = AssistantChange(null, later)
        val changes = listOf(edit, AssistantChange(null, note.copy(id = 0L)), tomorrow,
            AssistantChange(null, later.copy(title = "另一条")))
        assertEquals(listOf(edit, tomorrow), planAssistantWrites(changes, listOf(note), emptyList(), zone = zone))
        val occupied = listOf(note, later.copy(id = 13L))
        val move = AssistantChange(note, note.copy(timestamp = later.timestamp))
        assertTrue(planAssistantWrites(listOf(move), occupied, emptyList(), zone = zone).isEmpty())
    }

    @Test fun aNewLinkMustMatchTheCurrentPlaceWhileUnrelatedEditsKeepHistoricalNames() {
        val cafe = Place(id = 4L, name = "咖啡店", kind = PlaceKind.OTHER)
        val linked = second.copy(placeId = cafe.id, placeName = cafe.name)
        val update = AssistantChange(second, linked)
        assertEquals(listOf(update), planAssistantWrites(listOf(update), listOf(second), listOf(cafe)))
        assertTrue(planAssistantWrites(listOf(update), listOf(second), listOf(cafe.copy(name = "新名字"))).isEmpty())
        assertTrue(planAssistantWrites(listOf(update), listOf(second), emptyList()).isEmpty())
        val historical = AssistantChange(linked, linked.copy(amountCents = 500L))
        assertEquals(listOf(historical), planAssistantWrites(listOf(historical), listOf(linked), emptyList()))
    }

    @Test fun undoRequiresTheExactRecycleCopyAndAFreeOriginalIdAndDay() {
        val copy = RecycleBinEntry(123L, note, first.timestamp)
        val removed = AssistantStorageResult(listOf(AssistantChange(note, null)), 0, listOf(copy))
        fun undo(entries: List<LedgerEntry>, bin: List<RecycleBinEntry>) =
            planAssistantWrites(removed.inverse(), entries, emptyList(), removed.restorable(bin), zone)
        assertEquals(listOf(AssistantChange(null, note)), undo(emptyList(), listOf(copy)))
        assertTrue(undo(emptyList(), emptyList()).isEmpty())
        assertTrue(undo(emptyList(), listOf(copy.copy(recycleId = 124L))).isEmpty())
        assertTrue(undo(emptyList(), listOf(copy.copy(entry = note.copy(title = "已修改")))).isEmpty())
        assertTrue(undo(listOf(first.copy(id = note.id)), listOf(copy)).isEmpty())
        assertTrue(undo(listOf(note.copy(id = 99L)), listOf(copy)).isEmpty())
    }

    @Test fun undoOfMixedBatchOnlyTargetsStillIdenticalRowsAndReversesDayReservations() {
        val updated = first.copy(amountCents = 2000L)
        val added = note.copy(id = 11L, title = "新备注")
        val copy = RecycleBinEntry(120L, note, first.timestamp)
        val applied = AssistantStorageResult(listOf(
            AssistantChange(first, updated), AssistantChange(note, null),
            AssistantChange(null, added), AssistantChange(null, second)
        ), 2, listOf(copy))
        val rows = listOf(updated, added, second.copy(note = "后来修改"))
        val undo = planAssistantWrites(applied.inverse(), rows, emptyList(), applied.restorable(listOf(copy)), zone)
        assertEquals(listOf(AssistantChange(added, null), AssistantChange(null, note), AssistantChange(updated, first)), undo)
        val edited = listOf(updated.copy(routeOrigin = "苏州"), added.copy(title = "再编辑"))
        assertTrue(planAssistantWrites(applied.inverse(), edited, emptyList(), applied.restorable(listOf(copy)), zone).isEmpty())
    }
}

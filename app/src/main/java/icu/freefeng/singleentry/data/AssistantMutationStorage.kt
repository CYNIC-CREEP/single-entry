package icu.freefeng.singleentry.data

import androidx.core.database.sqlite.transaction
import java.time.Instant
import java.time.ZoneId

internal data class AssistantStorageResult(
    val changes: List<AssistantChange>,
    val skipped: Int,
    val recycled: List<RecycleBinEntry> = emptyList()
) {
    fun inverse() = changes.asReversed().map { AssistantChange(it.after, it.before) }

    // A later deletion of the same row is a different operation, even if its contents match.
    fun restorable(current: List<RecycleBinEntry>): Map<Long, RecycleBinEntry> {
        val expected = recycled.toHashSet()
        return current.filter { it in expected }.associateBy { it.entry.id }
    }
}

/** Called with the snapshot read inside the writer transaction. A non-null restore map marks undo. */
internal fun planAssistantWrites(
    changes: List<AssistantChange>,
    entries: List<LedgerEntry>,
    places: List<Place>,
    restore: Map<Long, RecycleBinEntry>? = null,
    zone: ZoneId = ZoneId.systemDefault()
): List<AssistantChange> {
    val saved = entries.associateBy(LedgerEntry::id)
    val placeNames = places.associate { it.id to it.name }
    val touched = mutableSetOf<Long>()
    fun noteDay(row: LedgerEntry?) = row?.takeIf { it.type == EntryType.NOTE }
        ?.let { Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() }
    val notes = entries.mapNotNull(::noteDay).groupingBy { it }.eachCount().toMutableMap()

    return changes.mapNotNull { change ->
        val before = change.before
        val after = if (restore != null) change.after else change.after?.forLedgerStorage(before)
        if (before == after) return@mapNotNull null
        val id = before?.id ?: after?.id ?: return@mapNotNull null
        if (id in touched) return@mapNotNull null
        when {
            before != null -> {
                if (id <= 0L || saved[id] != before || (after != null && after.id != id)) return@mapNotNull null
            }
            restore != null -> {
                if (id <= 0L || id in saved || restore[id]?.entry != after) return@mapNotNull null
            }
            id != 0L -> return@mapNotNull null
        }
        if (after != null) {
            // A historical entry may still name a place removed from favorites. Never bind a new
            // or changed reference to a place that has since been renamed or deleted.
            if (after.placeId != null && (before == null || before.placeId != after.placeId || before.placeName != after.placeName) &&
                (after.placeName == null || placeNames[after.placeId] != after.placeName)
            ) return@mapNotNull null
            val validAmount = if (after.type == EntryType.NOTE) after.amountCents == 0L else after.amountCents > 0L
            if (restore == null && (after.title.isBlank() || !validAmount)) return@mapNotNull null
        }
        val oldDay = noteDay(before)
        val newDay = noteDay(after)
        if (oldDay != newDay) {
            if (newDay != null && notes.getOrDefault(newDay, 0) > 0) return@mapNotNull null
            if (oldDay != null) notes[oldDay] = notes.getValue(oldDay) - 1
            if (newDay != null) notes[newDay] = 1
        }
        if (id != 0L) touched += id
        AssistantChange(before, after)
    }
}

internal fun LedgerDatabase.applyAssistantChanges(changes: List<AssistantChange>): AssistantStorageResult =
    writeAssistantChanges(changes, undo = null)

internal fun LedgerDatabase.undoAssistantChanges(applied: AssistantStorageResult): AssistantStorageResult =
    writeAssistantChanges(applied.inverse(), undo = applied)

private fun LedgerDatabase.writeAssistantChanges(
    changes: List<AssistantChange>,
    undo: AssistantStorageResult?
): AssistantStorageResult = writableDatabase.transaction {
    val now = System.currentTimeMillis()
    val restore = undo?.restorable(if (undo.recycled.isEmpty()) emptyList() else allRecycleBinEntries(now))
    val planned = planAssistantWrites(changes, allEntries(), allPlaces(), restore)
    val copies = mutableListOf<RecycleBinEntry>()
    val written = planned.map { change ->
        val before = change.before
        val after = change.after
        when {
            after == null -> {
                checkNotNull(before)
                if (undo == null) copies += recycleEntry(before, now)
                check(delete("ledger_entries", "id = ?", arrayOf(before.id.toString())) == 1)
            }
            before != null -> {
                check(update("ledger_entries", ledgerEntryValues(after), "id = ?", arrayOf(before.id.toString())) == 1)
            }
            restore != null -> {
                val copy = restore.getValue(after.id)
                val values = ledgerEntryValues(after).apply { put("id", after.id) }
                check(insertOrThrow("ledger_entries", null, values) == after.id)
                check(delete("recycle_bin", "recycle_id = ?", arrayOf(copy.recycleId.toString())) == 1)
            }
            else -> {
                val id = insertOrThrow("ledger_entries", null, ledgerEntryValues(after))
                return@map AssistantChange(null, after.copy(id = id))
            }
        }
        change
    }
    AssistantStorageResult(written, changes.size - written.size, copies)
}

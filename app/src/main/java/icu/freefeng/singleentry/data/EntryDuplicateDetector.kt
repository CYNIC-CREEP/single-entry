package icu.freefeng.singleentry.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

internal data class SharedImportPlan(
    val entries: List<LedgerEntry>,
    val duplicates: Int,
    val noteConflicts: Int
)

object EntryDuplicateDetector {
    internal fun key(entry: LedgerEntry): String = listOf(
        entry.type.value,
        entry.title.trim().lowercase(Locale.ROOT),
        entry.amountCents.toString(),
        entry.timestamp.toString(),
        entry.placeName.orEmpty().trim().lowercase(Locale.ROOT),
        entry.routeOrigin.orEmpty().trim().lowercase(Locale.ROOT),
        entry.routeDestination.orEmpty().trim().lowercase(Locale.ROOT),
        entry.note.trim().lowercase(Locale.ROOT)
    ).joinToString("\u0000")

    fun onlyNew(existing: List<LedgerEntry>, incoming: List<LedgerEntry>): Pair<List<LedgerEntry>, Int> {
        val known = existing.mapTo(mutableSetOf(), ::key)
        val fresh = incoming.filter { known.add(key(it)) }
        return fresh to (incoming.size - fresh.size)
    }

    internal fun planSharedImport(
        existing: List<LedgerEntry>,
        incoming: List<LedgerEntry>,
        zone: ZoneId = ZoneId.systemDefault()
    ): SharedImportPlan {
        val (fresh, duplicates) = onlyNew(existing, incoming)
        fun day(entry: LedgerEntry) = Instant.ofEpochMilli(entry.timestamp).atZone(zone).toLocalDate()
        val noteDays = mutableSetOf<LocalDate>()
        existing.forEach { if (it.type == EntryType.NOTE) noteDays.add(day(it)) }
        // Preserve existing daily notes, including notes already accepted earlier in this batch.
        val entries = fresh.mapNotNull { entry ->
            if (entry.type == EntryType.NOTE && !noteDays.add(day(entry))) null
            else if (entry.id == 0L) entry else entry.copy(id = 0L)
        }
        return SharedImportPlan(entries, duplicates, fresh.size - entries.size)
    }
}

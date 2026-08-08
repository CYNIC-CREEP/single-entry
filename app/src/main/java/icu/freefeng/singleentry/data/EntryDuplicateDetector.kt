package icu.freefeng.singleentry.data

import java.util.Locale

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
}

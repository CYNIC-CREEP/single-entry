package icu.freefeng.singleentry.data

import java.time.LocalDate
import java.util.Locale

internal data class BillShop(val name: String, val expenseCents: Long, val count: Int, val days: Int)

/** Analyze only explicitly recorded places. No guessing visits from a note or a purchase title. */
internal fun billShops(snapshot: BillExportSnapshot): List<BillShop> {
    if (!snapshot.options.includePlaces || !snapshot.options.includeSummary) return emptyList()
    class Totals(val name: String) {
        var cents = 0L
        var count = 0
        val dates = mutableSetOf<LocalDate>()
    }
    val totals = mutableMapOf<String, Totals>()
    val spaces = Regex("""\s+""")
    for (row in snapshot.entries) {
        if (row.type != EntryType.EXPENSE || row.amountCents <= 0L) continue
        val name = row.placeName?.trim()?.replace(spaces, " ")?.takeIf { it.isNotEmpty() } ?: continue
        val shop = totals.getOrPut(name.lowercase(Locale.ROOT)) { Totals(name) }
        shop.cents += row.amountCents
        shop.count++
        shop.dates.add(snapshot.dateOf(row))
    }
    return totals.values.map { BillShop(it.name, it.cents, it.count, it.dates.size) }
        .sortedWith(compareByDescending<BillShop> { it.expenseCents }.thenByDescending { it.count }.thenBy { it.name })
}

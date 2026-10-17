package icu.freefeng.singleentry.data

/** Presentation-only markers: never taxonomy IDs or selectable marker options. */
internal fun bareMealMarker(title: String): String? = when (title.trim()) {
    "早餐" -> "早"
    "午餐" -> "午"
    "晚餐" -> "晚"
    "夜宵" -> "夜"
    "食堂" -> "canteen"
    else -> null
}

internal fun passiveMealMarkerOf(entry: LedgerEntry): String? =
    if (entry.type == EntryType.EXPENSE) bareMealMarker(entry.title) else null

internal fun entryExpenseMarkerLabel(entry: LedgerEntry, category: String): String =
    if (passiveMealMarkerOf(entry) != null &&
        category in setOf("food", "meal", "multi:meals:其他餐食")) "正餐主食"
    else categoryOf(category).label

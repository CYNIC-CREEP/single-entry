package icu.freefeng.singleentry.data

import java.text.Normalizer

/** Presentation-only markers: never taxonomy IDs or selectable marker options. */
internal fun bareMealMarker(title: String): String? = when (
    Normalizer.normalize(title, Normalizer.Form.NFKC)
        .filterNot { Character.getType(it) == Character.FORMAT.toInt() }.trim()
) {
    "早餐", "早饭" -> "早"
    "午餐", "午饭" -> "午"
    "晚餐", "晚饭" -> "晚"
    "夜宵", "宵夜" -> "夜"
    "食堂" -> "canteen"
    else -> null
}

internal fun passiveMealMarkerOf(entry: LedgerEntry): String? =
    if (entry.type == EntryType.EXPENSE) bareMealMarker(entry.title) else null

internal fun entryExpenseMarkerLabel(entry: LedgerEntry, category: String): String =
    if (passiveMealMarkerOf(entry) != null &&
        category in setOf("food", "meal", "multi:meals:其他餐食")) "正餐主食"
    else categoryOf(category).label

package icu.freefeng.singleentry.data

/** Ignore storage-only repairs and aliases; preview only effective label changes. */
internal fun tagRecognitionChangeDetail(
    entry: LedgerEntry,
    candidates: List<String>,
    multiLevelEnabled: Boolean
): String? {
    fun canonical(id: String): String = when (val value = canonicalMultiExpenseCategory(id)) {
        "food" -> "meal"
        "multi-group:misc", "multi:misc:其他杂项" -> "other"
        else -> value
    }
    val before = if (multiLevelEnabled) {
        entry.multiLevelCategories.filter(::isMultiExpenseCategory).ifEmpty {
            listOf(entry.category)
        }
    } else listOf(entry.category)
    val oldIds = before.map(::canonical).distinct()
    val newIds = candidates.map(::canonical).distinct()
    if (newIds.isEmpty() || oldIds.toSet() == newIds.toSet()) return null
    fun label(id: String): String {
        val item = multiExpenseItemOf(id)
        return if (item != null) {
            (multiExpenseGroupOf(item.groupId)?.label ?: item.groupId) + "/" + item.label
        } else categoryOf(id).label
    }
    return "标签：" + oldIds.joinToString("、", transform = ::label) + " → " +
        newIds.joinToString("、", transform = ::label)
}

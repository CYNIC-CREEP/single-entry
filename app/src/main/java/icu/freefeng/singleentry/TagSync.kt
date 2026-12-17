package icu.freefeng.singleentry

import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.EntryClassifier
import icu.freefeng.singleentry.data.LedgerEntry
import icu.freefeng.singleentry.data.PlaceKind
import icu.freefeng.singleentry.data.brandedChickenSnackTag
import icu.freefeng.singleentry.data.canonicalMultiExpenseCategory
import icu.freefeng.singleentry.data.classifyMultiExpense
import icu.freefeng.singleentry.data.classifyMultiExpenseForPlace
import icu.freefeng.singleentry.data.classifyMultiExpenseLeaves
import icu.freefeng.singleentry.data.isMultiExpenseGroupCategory
import icu.freefeng.singleentry.data.matchingExpenseLeaves
import icu.freefeng.singleentry.data.multiExpenseGroupIdOfCategory
import icu.freefeng.singleentry.data.multiExpenseItemOf
import icu.freefeng.singleentry.data.selectExpenseTags
import icu.freefeng.singleentry.data.singleCategoryToMultiExpense
import icu.freefeng.singleentry.data.tagRecognitionChangeDetail
import icu.freefeng.singleentry.data.withExpenseTags
import icu.freefeng.singleentry.data.withMultiExpenseTags

internal fun snackTagRepairUpdates(
    entries: List<LedgerEntry>,
    isManual: (LedgerEntry) -> Boolean,
    isDismissed: (LedgerEntry, List<String>) -> Boolean,
): List<LedgerEntry> = entries.mapNotNull { entry ->
    if (entry.id <= 0 || entry.type != EntryType.EXPENSE) return@mapNotNull null
    val snack = brandedChickenSnackTag(entry.title) ?: return@mapNotNull null
    if (isManual(entry)) return@mapNotNull null
    val original = entry.withMultiExpenseTags().multiLevelCategories
    val corrected = original.map { tag ->
        when (tag) {
            "multi-group:groceries", "multi:groceries:其他用品", "multi-group:misc" -> snack
            "multi:groceries:凤爪" -> if (snack == "multi:groceries:鸡爪") snack else tag
            "multi:fresh:鲜鸡翅", "multi-group:fresh", "multi:fresh:其他生鲜" ->
                if (snack == "multi:groceries:鸡翅") snack else tag
            else -> tag
        }
    }.distinct()
    if (original == corrected || isDismissed(entry, corrected)) return@mapNotNull null
    entry.withExpenseTags(corrected)
}

internal fun recognizedExpenseTags(
    entry: LedgerEntry,
    allowMultiple: Boolean,
    learnedRules: List<String> = emptyList(),
    placeKind: PlaceKind? = null,
): List<String> {
    if (entry.type != EntryType.EXPENSE) return emptyList()
    val text = "${entry.title} ${entry.note}".trim()
    val matches = matchingExpenseLeaves(text)
    val savedPrimary = entry.category.takeIf { entry.id > 0 }
    if (matches.isNotEmpty()) {
        // A remembered label from an older classifier must not suppress other named purchases.
        val preferred = savedPrimary?.takeIf { it in matches }
            ?: learnedRules.firstOrNull { it in matches }?.takeIf { allowMultiple }
        return selectExpenseTags(matches, allowMultiple, preferred)
    }
    val learned = resolveExpenseRule(entry, learnedRules, allowMultiple = true)
    if (learned.isNotEmpty()) return selectExpenseTags(learned, allowMultiple, savedPrimary)
    if (entry.id > 0 && entry.multiLevelCategories.any { multiExpenseItemOf(it) != null }) {
        return entry.multiLevelCategories
    }
    val fallback = classifyMultiExpenseForPlace(text, placeKind) ?: classifyMultiExpense(text)
    if (entry.id > 0 && fallback == null) return entry.multiLevelCategories
    return listOf(fallback ?: singleCategoryToMultiExpense(EntryClassifier.classifyExpense(text)))
}

internal fun buildRecognizedExpenseUpdates(
    entries: List<LedgerEntry>,
    allowMultiple: Boolean,
    isManual: (LedgerEntry) -> Boolean,
    isDismissed: (LedgerEntry, List<String>) -> Boolean,
    rules: (String) -> List<String>,
): List<LedgerEntry> = entries.mapNotNull { entry ->
    if (entry.type != EntryType.EXPENSE || isManual(entry)) return@mapNotNull null
    val tags = recognizedExpenseTags(entry, allowMultiple, rules(entry.title))
    if (tagRecognitionChangeDetail(entry, tags) == null || isDismissed(entry, tags)) return@mapNotNull null
    entry.withExpenseTags(tags)
}

internal fun buildExpenseTagSyncUpdates(
    sourceEntries: List<LedgerEntry>,
    multiTagSelectionEnabled: Boolean,
    isManual: (LedgerEntry) -> Boolean,
    isDismissed: (LedgerEntry, List<String>) -> Boolean = { _, _ -> false },
    multiRule: (String) -> List<String>
): List<LedgerEntry> = sourceEntries.asSequence()
    .filter { it.type == EntryType.EXPENSE && !isManual(it) }
    .mapNotNull { entry ->
        val current = entry.withMultiExpenseTags()
        val proposed = resolveExpenseRule(current, multiRule(entry.title), multiTagSelectionEnabled)
        val primary = proposed.firstOrNull() ?: return@mapNotNull null
        if (current.category == primary && current.multiLevelCategories == proposed) return@mapNotNull null
        if (isDismissed(current, proposed)) return@mapNotNull null
        current.copy(
            category = primary,
            multiLevelCategory = primary,
            multiLevelCategories = proposed
        )
    }
    .toList()

/** Use the same precision rules for learned tags in the editor, clipboard and both preview actions. */
internal fun resolveExpenseRule(entry: LedgerEntry, rules: List<String>, allowMultiple: Boolean): List<String> {
    val learned = rules.map(::canonicalMultiExpenseCategory)
        .filter { multiExpenseItemOf(it) != null || isMultiExpenseGroupCategory(it) }
        .distinct()
    if (learned.isEmpty()) return emptyList()
    val hasGroupRule = learned.any(::isMultiExpenseGroupCategory)
    val candidates = if (hasGroupRule) refineExpenseGroups(entry, learned) else learned
    // A stale group which supplies no new information must leave the original selection intact.
    val primary = candidates.firstOrNull() ?: return entry.multiLevelCategories
    // Legacy single-level rules may also map to another leaf (e.g. 泡芙 → 蛋糕).
    // Retain the precise current match when the title gives no support for the proposed replacement.
    val savedPrimary = entry.multiLevelCategories.firstOrNull()
    if (savedPrimary != null && savedPrimary != primary && multiExpenseItemOf(savedPrimary) != null) {
        val titleMatches = classifyMultiExpenseLeaves(entry.title)
        if (titleMatches.firstOrNull() == savedPrimary && primary !in titleMatches) {
            return entry.multiLevelCategories
        }
    }
    val extras = entry.multiLevelCategories.drop(1)
    return when {
        !allowMultiple -> listOf(primary) + extras
        hasGroupRule -> candidates + extras
        else -> candidates
    }.distinct()
}

private fun refineExpenseGroups(entry: LedgerEntry, learned: List<String>): List<String> {
    val savedLeaves = entry.multiLevelCategories.mapNotNull(::multiExpenseItemOf)
    val savedLeafIds = savedLeaves.mapTo(mutableSetOf()) { it.id }
    val titleLeaves by lazy {
        classifyMultiExpenseLeaves(entry.title).mapNotNull(::multiExpenseItemOf)
    }
    val candidates = learned.flatMap { category ->
        val group = multiExpenseGroupIdOfCategory(category)
        if (group == null) return@flatMap listOf(category)
        val savedInGroup = savedLeaves.filter { it.groupId == group }.map { it.id }
        if (savedInGroup.isNotEmpty()) return@flatMap savedInGroup
        val recognizedInGroup = titleLeaves.filter { it.groupId == group }.map { it.id }
        if (recognizedInGroup.isNotEmpty()) return@flatMap recognizedInGroup
        // A historical group rule can still update a group-only record, but
        // cannot take the place of a known leaf in a more specific record.
        if (savedLeaves.isEmpty()) listOf(category) else emptyList()
    }.distinct()
    // Group rules that merely point at existing leaves should not promote an
    // extra tag or reorder an existing selection.
    return if (savedLeaves.isNotEmpty() && candidates.all { it in savedLeafIds } &&
        learned.all(::isMultiExpenseGroupCategory)
    ) emptyList() else candidates
}

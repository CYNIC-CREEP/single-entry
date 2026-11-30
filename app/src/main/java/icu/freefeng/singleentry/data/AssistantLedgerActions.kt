package icu.freefeng.singleentry.data

import java.time.Instant
import java.time.ZoneId

internal sealed interface AssistantLedgerAction {
    data class Relabel(val question: String, val subject: String, val requestedTag: String?) : AssistantLedgerAction
    data class Feedback(val question: String, val text: String) : AssistantLedgerAction
}

private val feedbackAction = Regex("反馈|报告问题")
private val feedbackTopic = Regex("标签|图标|分类")
private val changeTag = Regex("(?:改|换|重设|调整|修改|更正|重新分类|不合适|不对).{0,16}(?:标签|分类|标记)|(?:标签|分类|标记).{0,16}(?:改|换|调整|不合适|不对)")
private val changeDestination = Regex("(?:改(?:成|为|到)|换(?:成|为|到)|归(?:到|为|入)|设为|标(?:记|成|为)为?)")
private val subjectPrefix = Regex("^(?:(?:请|麻烦|能不能|可以|小橘|帮我|给我|把|将|一下)[，、：:\\s]*)+")
private val subjectSuffix = Regex("(?:的)?(?:这笔|那笔)?(?:账目|订单|支出|收入|标签|分类|标记)+$")
private val genericReference = Regex("这笔|那笔|刚才|上面|这一笔|刚刚|这条|那条|这个|那个|当前")

internal fun assistantLedgerAction(question: String): AssistantLedgerAction? {
    val text = question.trim().take(800)
    if (text.isBlank()) return null
    val compact = text.removeSuffix("。").removeSuffix("！").trim()
    val wantsFeedback = feedbackAction.containsMatchIn(compact) && feedbackTopic.containsMatchIn(compact) &&
        Regex("^(?:小橘[，、：:\\s]*)?(?:请|麻烦|帮我|给我|能不能|可以|想|我想|提交|写|发|提|反馈|建议|报告)|(?:写|提交|发个|提个).{0,5}反馈").containsMatchIn(compact)
    if (wantsFeedback) {
        var draft = compact.replace(
            Regex("^(?:小橘[，、：:\\s]*)?(?:(?:请|麻烦|帮我|给我|我想|想)[\\s]*)*(?:(?:写|提交|发|提|报告)(?:一个|一份|个)?)?\\s*反馈(?:问题)?[：:，,\\s]*"),
            ""
        ).trim()
        draft = draft.replace(Regex("[，,\\s]*(?:(?:请|帮我)?(?:写|提交|发|提)(?:一个|一份|个)?反馈(?:问题)?|反馈一下)[。！!？?]?$"), "").trim()
        if (draft.isBlank()) draft = compact
        return AssistantLedgerAction.Feedback(text, draft)
    }
    if (Regex("^(?:为什么|如何|怎么|怎样|能否|你能否|你可以).{0,10}(?:修改|改|换|设置|调整).{0,8}(?:标签|分类|标记)[？?]?$")
            .matches(compact)) return null
    val separator = changeDestination.find(compact)
    val explicitRecordChange = separator != null && Regex("^(?:(?:请|麻烦|能不能|可以|小橘[，、：:\\s]*|帮我|给我)[，、：:\\s]*)*(?:把|将|这笔|那笔)")
        .containsMatchIn(compact)
    if (!changeTag.containsMatchIn(compact) && !explicitRecordChange) return null
    val target = separator?.let {
        compact.substring(it.range.last + 1).trim(' ', '「', '」', '“', '”', '。', '？', '?', '！', '!', '，', ',')
            .removeSuffix("标签").removeSuffix("分类").trim().takeIf(String::isNotBlank)
    }
    return AssistantLedgerAction.Relabel(text, compact.substring(0, separator?.range?.first ?: compact.length), target)
}

internal data class AssistantTagOption(val id: String, val label: String, val group: String = "") {
    val displayName: String get() = if (group.isBlank()) label else "$group / $label"
}

internal fun assistantTagOptions(entry: LedgerEntry, preferences: AppPreferences): List<AssistantTagOption> = when {
    entry.type == EntryType.NOTE -> emptyList()
    entry.type == EntryType.INCOME -> orderedIncomeSources(preferences)
        .filterNot { it.value in preferences.hiddenIncomeSources }.map { AssistantTagOption(it.value, it.label) }
    !preferences.multiLevelExpenseEnabled -> orderedExpenseCategories(preferences)
        .filterNot { it.value in preferences.hiddenExpenseCategories }.map { AssistantTagOption(it.value, it.label) }
    else -> orderedMultiExpenseGroups(preferences)
        .filterNot { it.id in preferences.hiddenMultiExpenseGroups }
        .flatMap { group ->
            listOf(AssistantTagOption(multiExpenseGroupCategory(group.id), group.label)) +
                orderedMultiExpenseItems(group, preferences).filterNot { it.id in preferences.hiddenMultiExpenseItems }
                    .map { AssistantTagOption(it.id, it.label, group.label) }
        }
}

internal fun assistantExactTag(requested: String, choices: List<AssistantTagOption>): AssistantTagOption? {
    val name = normalizeAssistantText(requested)
    return choices.singleOrNull { option ->
        sequenceOf(option.label, option.displayName, "${option.group}/${option.label}")
            .any { name == normalizeAssistantText(it) }
    }
}

internal fun assistantExistingTag(entry: LedgerEntry): String? =
    if (entry.type == EntryType.INCOME) canonicalIncomeSource(entry.incomeSource) else canonicalMultiExpenseCategory(entry.category)

internal fun assistantLocalTagSuggestion(
    entry: LedgerEntry,
    preferences: AppPreferences,
    choices: List<AssistantTagOption>
): AssistantTagOption? {
    val predicted = when {
        entry.type == EntryType.INCOME -> EntryClassifier.classifyIncome(entry.title)
        preferences.multiLevelExpenseEnabled -> classifyMultiExpense(entry.title)
        else -> EntryClassifier.classifyExpense(entry.title)
    }
    val excluded = setOf("other", "multi-group:misc", "multi:misc:其他杂项")
    return choices.firstOrNull {
        it.id == predicted && it.id !in excluded && it.id != assistantExistingTag(entry)
    }
}

internal data class AssistantRelabelCandidates(val rows: List<LedgerEntry>, val autoSelect: LedgerEntry? = null)

/** Rows never leave the local device. Never infer a target from recency alone. */
internal fun findAssistantRelabelCandidates(
    request: AssistantLedgerAction.Relabel,
    entries: List<LedgerEntry>,
    recent: List<LedgerEntry>,
    now: Long,
    zone: ZoneId = ZoneId.systemDefault()
): AssistantRelabelCandidates {
    val period = assistantQueryPeriod(request.subject, Instant.ofEpochMilli(now).atZone(zone).toLocalDate())
    if (period.error != null) return AssistantRelabelCandidates(emptyList())
    val subject = normalizeAssistantText(request.subject)
    val titleSubject = subject.replace(subjectPrefix, "").replace(subjectSuffix, "").trim()
    val eligible = entries.asSequence().filter {
        it.id > 0L && it.type != EntryType.NOTE && it.timestamp <= now &&
            (!period.explicit || Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate().let {
                date -> (period.start == null || date >= period.start) && date <= period.end
            })
    }.toList()
    val named = eligible.filter {
        val title = normalizeAssistantText(it.title)
        title.isNotEmpty() && (title == titleSubject || title.length >= 2 && title in titleSubject)
    }
    if (named.isNotEmpty()) {
        // Titles like "奶茶" are not also a match for "芋泥奶茶" once the more
        // specific name has been mentioned. Distinct same-name rows still need a tap.
        val distinctNames = named.map { normalizeAssistantText(it.title) }.distinct()
        val mostSpecific = named.filter { candidate ->
            val title = normalizeAssistantText(candidate.title)
            distinctNames.none { other -> other.length > title.length && title in other }
        }
        return AssistantRelabelCandidates(mostSpecific, mostSpecific.singleOrNull())
    }
    val recentIds = recent.mapTo(mutableSetOf(), LedgerEntry::id)
    val previousRows = eligible.filter { it.id in recentIds }
    if (genericReference.containsMatchIn(subject) && !period.explicit && previousRows.isNotEmpty()) {
        return AssistantRelabelCandidates(previousRows, previousRows.singleOrNull())
    }
    return AssistantRelabelCandidates(eligible.sortedWith(compareByDescending<LedgerEntry> { it.timestamp }.thenByDescending { it.id }))
}

internal data class AssistantRelabelPlan(val original: LedgerEntry, val tagId: String) {
    /** Apply only to the exact previewed revision and a still-visible permissible tag. */
    fun prepareConfirmed(current: LedgerEntry?, preferences: AppPreferences): LedgerEntry? {
        if (current == null || current != original || tagId == assistantExistingTag(original)) return null
        if (assistantTagOptions(current, preferences).none { it.id == tagId }) return null
        return when {
            current.type == EntryType.INCOME -> current.copy(incomeSource = tagId)
            !preferences.multiLevelExpenseEnabled -> current.copy(category = tagId, singleLevelCategory = tagId)
            else -> {
                val otherTags = if (!preferences.multiTagSelectionEnabled) emptyList() else current.multiLevelCategories
                    .map(::canonicalMultiExpenseCategory)
                    .filter { it != assistantExistingTag(current) && it != tagId && isMultiExpenseCategory(it) }
                current.copy(category = tagId, multiLevelCategory = tagId, multiLevelCategories = listOf(tagId) + otherTags.distinct())
            }
        }
    }
}

internal fun assistantSuggestedTagFromReply(reply: String, choices: List<AssistantTagOption>): AssistantTagOption? =
    choices.singleOrNull { it.id == reply.trim() }

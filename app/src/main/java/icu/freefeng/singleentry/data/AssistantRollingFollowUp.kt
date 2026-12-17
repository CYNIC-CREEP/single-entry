package icu.freefeng.singleentry.data

import java.time.LocalDate

private val followUpPeriodExpression = Regex(
    "${assistantRollingPeriodExpression.pattern}|${assistantCalendarPeriodExpression.pattern}|" +
        "上上月|上个月|上月|上星期|上周|前天|昨天|今天|今日|去年|前年"
)
private val periodFollowUpWords = Regex(
    "(?:那就|那|再看看|再看|看看|分别|各自|另外|还有|以及|和|与|跟|及|再|也|的|呢|呀|啊|吗|喔|哦|吧|[\\p{P}\\s])*"
)

internal fun assistantDateFollowUpPeriods(question: String, today: LocalDate): List<AssistantQueryPeriod>? {
    val text = normalizeAssistantText(question)
    if (!periodFollowUpWords.matches(followUpPeriodExpression.replace(text, " "))) return null
    val periods = followUpPeriodExpression.findAll(text).toList().map { match ->
        val phrase = match.value
        val period = assistantCalendarPeriods(phrase, today).singleOrNull() ?: assistantQueryPeriod(phrase, today)
        if (!period.explicit || period.error != null || period.start == null || period.start > today) return null
        period.copy(end = minOf(period.end, today), label = period.label.removeSuffix("（含今天）"))
    }.distinct()
    return periods.takeIf { it.size in 1..3 }
}

internal fun assistantReusableScope(scopes: List<AssistantQueryScope>): AssistantQueryScope? {
    val first = scopes.firstOrNull() ?: return null
    return first.takeIf {
        scopes.all { scope -> scope.copy(start = first.start, end = first.end, periodLabel = first.periodLabel) == first }
    }
}

/** Recover the user's intent from a beta1 conversation when its latest wording only asks to reconsider. */
internal fun assistantOriginalMerchantQuestion(previous: AssistantQueryTurn, merchants: AssistantMerchantIndex): String {
    val merchantName = previous.merchantName ?: return previous.question
    val filterName = normalizePlaceNameForComparison(merchantName)
    if (filterName.isBlank()) return previous.question
    val questions = listOf(previous.question) + previous.conversation.asReversed().map { it.question }
    return questions.firstOrNull { question ->
        normalizePlaceNameForComparison(question).contains(filterName) ||
            merchants.mentionedNames(question).any { normalizePlaceNameForComparison(it.name) == filterName }
    } ?: previous.question
}

/** Recognize date-only follow-ups and execute the same filters against the current ledger. */
internal fun buildAssistantRollingFollowUp(
    question: String,
    today: LocalDate,
    previous: AssistantQueryTurn?,
    merchants: AssistantMerchantIndex,
): List<AssistantQueryScope>? {
    if (previous == null) return null
    val periods = assistantDateFollowUpPeriods(question, today) ?: return null
    val template = previous.reusableScope ?: run {
        // Old beta1 turns already recorded the merchant when it was their only filter.
        val merchant = previous.merchantName?.takeIf(String::isNotBlank) ?: return null
        val merchantValue = normalizePlaceNameForComparison(merchant).takeIf(String::isNotBlank) ?: return null
        val filter = merchants.exactName(merchant)?.asFilter()
            ?: AssistantQueryFilter(AssistantFilterKind.MERCHANT, merchantValue, merchant)
        AssistantQueryScope(
            null, today, AssistantQueryFlow.EXPENSE, listOf(filter), emptyList(),
            false, emptySet(), AssistantQueryOrder.RECENT, 20,
            merchantDiningOnly = isAssistantMerchantDiningQuestion(assistantOriginalMerchantQuestion(previous, merchants))
        )
    }
    return periods.map { period ->
        template.copy(start = period.start, end = period.end, periodLabel = period.label)
    }
}

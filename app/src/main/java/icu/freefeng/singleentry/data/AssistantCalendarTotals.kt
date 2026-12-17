package icu.freefeng.singleentry.data

import java.time.LocalDate

internal val assistantCalendarPeriodExpression = Regex("本年度|这个月|这个星期|本星期|这星期|本周|这周|本月|这月|本年|今年")
private val calendarSeries = Regex(
    "(?:${assistantCalendarPeriodExpression.pattern})(?:(?:的|和|跟|与|以及|及|还有|[、,，/\\s])*(?:${assistantCalendarPeriodExpression.pattern}))*"
)
private val otherPeriod = Regex("上[周月年]|上个(?:月|星期)|去年|前年|季度|昨天|上次|过去|最近|近[\\d一二三四五六七八九十两]|\\d{1,4}[年月/-]")
private val merchantPeriodWords = Regex(
    "(?:最近|近|过去)(?:半年|(?:\\d+|[一二两三四五六七八九十])个?(?:天|周|星期|月|年))?|" +
        "近期|这阵子|这段时间|前天|昨天|今天|今日|上上月|上个月|上月|上周|上星期|去年|前年|累计|全部历史"
)
private val questionWords = Regex(
    "可不可以|能不能|能否|麻烦|请|帮我|给我|整理|汇总|统计|计算|算一下|算算|看一下|看看|查一下|查查|" +
        "说一下|说一说|说说|告诉我|报一下|列一下|列出来|列下|顺便|分别|各自|每个|一共|总共|截至今天|到今天|具体数字|数字|数据|" +
        "(?:花费|花了|花掉|赚了|进账了|收入了|消费了|支出了|花|有|是)?(?:多少(?:钱|元|次|笔|单|顿|回|趟)?|几(?:次|笔|单|顿|回|趟))|" +
        "吃过|吃了|喝过|喝了|买过|买了|去过|去了|点了|付了|下单|花费|花了|赚了|总额|金额|合计|总计|支出|收入|进账|收支|结余|开销|消费|账单|账本|记录了|记录|记了|各有|各是|都是|各|都"
)
private val leftoverSeparators = Regex("[\\p{P}\\p{Z}\\s]|以及|还有")
private val incomeTerms = Regex("收入|进账|赚了")
private val expenseTerms = Regex("支出|消费|花|开销|吃过|吃了|喝了|买了|去了|付了|下单")
private val countOrAmountQuestion = Regex("多少|几(?:次|笔|单|顿|回|趟)|总额|合计|具体数字")
private val requiresAnalysis = Regex(
    "不含|不包括|排除|除了|除去|扣除|不算|仅限|工作日|周末|大于|小于|不少于|超过|最多|最少|最贵|最便宜|" +
        "前几|最后|最高|最低|平均|均价|每(?:份|顿|笔|次|单|天|日)|占比|差额|差多少|同比|环比|对比|比较|相比|" +
        "趋势|预测|预算|怎么|为什么|为啥|建议|算不算|是否|是不是|明细|详情|详细|分布|人均|单价|一份|划算|口味|菜单|" +
        "(?:周|星期)[一二三四五六日天](?!共)|\\d+(?:[.．]\\d+)?\\s*(?:元|块)"
)

internal fun assistantAsksForSimpleTotals(question: String): Boolean =
    countOrAmountQuestion.containsMatchIn(question) && permitsTotalsSummary(question)

private fun permitsTotalsSummary(question: String): Boolean =
    !requiresAnalysis.containsMatchIn(question) && assistantLedgerNameIntent(question) == null

private fun totalsSubject(questionWithoutPeriods: String): String = questionWords.replace(questionWithoutPeriods, "")
    .replace(leftoverSeparators, "").trim('的', '呢', '呀', '啊', '吗', '喔', '哦', '吧')
    .removePrefix("那就").removePrefix("那").removePrefix("也").removePrefix("再")
    .trim('的')

private fun String.withoutSpeaker() = removePrefix("我").removePrefix("在").trim('的')

internal fun assistantMerchantTotalsSubjects(question: String): List<String> {
    if (!assistantAsksForSimpleTotals(question)) return emptyList()
    val subject = totalsSubject(merchantPeriodWords.replace(calendarSeries.replace(question, " "), " "))
    return listOf(subject, subject.withoutSpeaker()).filter(String::isNotBlank).distinct()
}

internal fun assistantCalendarPeriods(question: String, today: LocalDate): List<AssistantQueryPeriod> =
    assistantCalendarPeriodExpression.findAll(normalizeAssistantText(question)).map { match ->
        when (match.value) {
            "本周", "这周", "本星期", "这星期", "这个星期" -> "本周"
            "本月", "这月", "这个月" -> "本月"
            else -> "本年"
        }
    }.distinct().map { label ->
        // The single-period parser also serves historical queries. Current summaries end today.
        assistantQueryPeriod(label, today).copy(label = label, end = today)
    }.toList()

internal fun alignAssistantCalendarScopes(
    scopes: List<AssistantQueryScope>,
    periods: List<AssistantQueryPeriod>,
): List<AssistantQueryScope>? {
    val remaining = scopes.toMutableList()
    val ordered = periods.map { period ->
        // The week, month and year may start on the same day. Match each scope only once.
        val index = remaining.indexOfFirst {
            it.start == period.start && it.end == period.end && (it.periodLabel == null || it.periodLabel == period.label)
        }
        if (index < 0) return null
        remaining.removeAt(index).copy(periodLabel = period.label)
    }
    return ordered + remaining
}

/** Build a local plan only when all selected periods share a clearly identified subject. */
internal fun buildAssistantCalendarTotals(
    question: String,
    periods: List<AssistantQueryPeriod>,
    previous: AssistantQueryTurn?,
    merchants: AssistantMerchantIndex,
): List<AssistantQueryScope>? {
    if (periods.size < 2 || !permitsTotalsSummary(question)) return null
    val text = normalizeAssistantText(question)
    val withoutPeriods = calendarSeries.replace(text, " ")
    if (otherPeriod.containsMatchIn(withoutPeriods)) return null
    val wantsIncome = incomeTerms.containsMatchIn(withoutPeriods)
    val wantsExpenses = expenseTerms.containsMatchIn(withoutPeriods)
    val wantsBoth = "收支" in withoutPeriods || "结余" in withoutPeriods || wantsIncome && wantsExpenses
    // “本周支出、本月收入” has different filters, unlike “本周和本月的收支”.
    if (wantsIncome && wantsExpenses && calendarSeries.findAll(text).count() > 1) return null

    val rawSubject = totalsSubject(withoutPeriods)
    val subject = rawSubject.withoutSpeaker().takeUnless { it in setOf("和", "与", "及", "跟") }.orEmpty()
    val mentionsFlow = wantsBoth || wantsIncome || wantsExpenses
    if (subject.isBlank() && !mentionsFlow) {
        previous?.reusableScope?.let { scope ->
            return periods.map { scope.copy(start = it.start, end = it.end, periodLabel = it.label) }
        }
    }
    val inheritedShop = if (subject.isBlank() && !mentionsFlow) previous?.merchantName else null
    val filter = when {
        inheritedShop != null -> merchants.exactName(inheritedShop)?.asFilter() ?: return null
        subject.isBlank() && previous?.scopeSummary?.contains(" · ") == true && !mentionsFlow -> return null
        subject.isBlank() -> null
        subject in setOf("餐饮", "饮食", "吃喝", "伙食") -> AssistantQueryFilter(AssistantFilterKind.DINING, "餐饮", "餐饮")
        else -> (merchants.exactName(rawSubject) ?: merchants.exactName(subject))?.asFilter()
            ?: assistantExactCategoryFilter(subject) ?: return null
    }
    val flow = when {
        filter?.kind == AssistantFilterKind.SOURCE -> if (wantsExpenses) return null else AssistantQueryFlow.INCOME
        filter != null -> if (wantsIncome) return null else AssistantQueryFlow.EXPENSE
        wantsBoth -> AssistantQueryFlow.BOTH
        wantsIncome -> AssistantQueryFlow.INCOME
        wantsExpenses -> AssistantQueryFlow.EXPENSE
        else -> AssistantQueryFlow.BOTH
    }
    val merchantDiningOnly = filter?.kind == AssistantFilterKind.MERCHANT &&
        isAssistantMerchantDiningQuestion(
            if (inheritedShop != null && previous != null) assistantOriginalMerchantQuestion(previous, merchants) else text
        )
    return periods.map {
        AssistantQueryScope(
            it.start, it.end, flow, listOfNotNull(filter), emptyList(),
            false, emptySet(), AssistantQueryOrder.RECENT, 20, it.label, merchantDiningOnly
        )
    }
}

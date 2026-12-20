package icu.freefeng.singleentry.data

import java.time.LocalDate
import kotlin.text.StringBuilder

private val merchantTerms = mapOf(
    PlaceKind.RESTAURANT to setOf("餐厅", "餐馆", "饭店", "食堂", "餐饮店", "外卖店"),
    PlaceKind.TEA_DRINK to setOf("茶饮店", "奶茶店", "咖啡店", "咖啡馆", "饮品店"),
    PlaceKind.SUPERMARKET to setOf("超市", "商超", "便利店", "商超门店"),
    PlaceKind.BAKERY to setOf("烘焙", "烘焙店", "蛋糕店", "面包店", "糕点店")
)

internal fun assistantPlaceKind(text: String): PlaceKind? {
    val term = normalizeAssistantText(text)
    return merchantTerms.entries.firstOrNull { (kind, words) -> term == kind.value || term in words }?.key
}

private val genericMealNames = setOf("早餐", "早饭", "午餐", "午饭", "晚餐", "晚饭", "夜宵", "外卖", "简餐", "正餐", "火锅", "包子")
private val restaurantTitle = Regex("餐厅|餐馆|饭店|食堂|酒楼|小馆|快餐|外卖")
private val recentMerchantQuestion = Regex("最近|近期|这阵子|这段时间|最新|刚刚|刚才")
private val comparisonQuestion = Regex("对比|比较|相比|分别|最多|最少|最贵|最便宜|排除|除了|不包括|不含|不算|仅限|工作日|周末|大于|小于|不少于|超过")
private val merchantListQuestion = Regex("哪(?:些|几家|家)|有哪|去过什么|吃过什么")
private val nameConfirmation = Regex("不是|是不是|是否|是.+吗|看错|漏了|还有|那.+呢")
private val diningQuestion = Regex("[吃喝](?:了|过)|去[吃喝]|用餐|堂食|吃饭")
private val diningPlaceKinds = setOf(PlaceKind.RESTAURANT, PlaceKind.TEA_DRINK, PlaceKind.BAKERY)
private val unspecifiedExpenseTags = setOf("other", "multi-group:misc", "multi:misc:其他杂项")
private val merchantLedgerContext = Regex(
    "账本|账单|账目|账里|消费|花了|支出|吃过|吃了|吃的|喝过|喝了|买过|买了|去过|去了|去的|" +
        "下单|点了|付了|记过|记了|我(?:最近|上次)|(?:最近|近期|上次)(?:都)?去哪"
)

internal data class AssistantMerchant(val name: String, val kind: PlaceKind)

internal fun AssistantMerchant.asFilter() = AssistantQueryFilter(AssistantFilterKind.MERCHANT, name, name)

internal fun isAssistantMerchantDiningQuestion(question: String): Boolean =
    diningQuestion.containsMatchIn(normalizeAssistantText(question))

/** A query-scoped view of saved places and the existing offline place catalogue. */
internal class AssistantMerchantIndex(places: List<Place>) {
    private val savedIds = places.filter { it.id > 0 }.associateBy { it.id }
    // Resolve user-defined restaurant aliases once per query. Never expand the whole catalogue per row.
    private val restaurantAliases by lazy {
        buildMap {
            for (place in places) {
                if (place.kind != PlaceKind.RESTAURANT || place.aliases.isEmpty()) continue
                val terms = listOf(place.name) + place.aliases
                for (term in terms) {
                    val key = normalizePlaceNameForComparison(term)
                    if (key.length >= 2 && key !in genericMealNames) put(key, terms)
                }
            }
        }
    }

    internal fun restaurantNamesFor(receipt: String): List<String> =
        if (restaurantAliases.isEmpty()) emptyList()
        else restaurantAliases[normalizePlaceNameForComparison(receipt)].orEmpty()

    private val names by lazy {
        val knownNames = (places.map { Triple(it.name, it.kind, it.aliases) } +
            PlaceCatalog.entries.map { Triple(it.name, it.kind, emptyList()) })
        knownNames.flatMap { (name, kind, aliases) ->
            val merchant = AssistantMerchant(canonicalPlaceName(name, kind), kind)
            (aliases + name + canonicalPlaceAliases(name, kind)).map { alias ->
                normalizePlaceNameForComparison(alias) to merchant
            }
        }.filter { (name, _) -> name.length >= 2 && assistantPlaceKind(name) == null && name !in genericMealNames }
            .distinctBy { it.first }.sortedByDescending { it.first.length }
    }
    private val namesByFirstLetter by lazy { names.groupBy { it.first.first() } }
    private val matchedNames = mutableMapOf<String, AssistantMerchant?>()

    private fun findName(text: String): AssistantMerchant? {
        val value = normalizePlaceNameForComparison(text)
        if (value.length < 2) return null
        return matchedNames.getOrPut(value) {
            var longest = 0
            var found: AssistantMerchant? = null
            value.forEachIndexed { index, first ->
                val match = namesByFirstLetter[first]?.firstOrNull { (term, _) ->
                    term.length > longest && value.startsWith(term, index)
                }
                if (match != null) {
                    longest = match.first.length
                    found = match.second
                }
            }
            found
        }
    }

    fun mentionedNames(question: String): List<AssistantMerchant> {
        val text = normalizePlaceNameForComparison(question)
        val remaining = StringBuilder(text)
        val merchants = mutableListOf<AssistantMerchant>()
        for ((term, merchant) in names) {
            val at = remaining.indexOf(term)
            if (at < 0) continue
            remaining.replace(at, at + term.length, " ".repeat(term.length))
            if (merchant !in merchants) merchants += merchant
            if (merchants.size == 3) break
        }
        return merchants
    }

    fun exactName(name: String): AssistantMerchant? {
        val normalized = normalizePlaceNameForComparison(name)
        return names.firstOrNull { (alias, _) -> alias == normalized }?.second
    }

    fun recordedName(entry: LedgerEntry): String? =
        entry.placeName?.trim()?.takeIf(String::isNotEmpty) ?: entry.placeId?.let(savedIds::get)?.name

    fun recognizedName(entry: LedgerEntry): String? =
        if (recordedName(entry) == null) findName(entry.title)?.name else null

    fun kind(entry: LedgerEntry, category: String, tags: List<String>): PlaceKind? {
        entry.placeId?.let(savedIds::get)?.let { return it.kind }
        val recorded = recordedName(entry).orEmpty()
        findName(recorded)?.let { return it.kind }
        detectKindWords(recorded)?.let { return it }
        findName(entry.title)?.let { return it.kind }
        val text = normalizeAssistantText(entry.title)
        detectKindWords(text)?.let { return it }
        if (restaurantTitle.containsMatchIn(text) || tags.any { tag ->
                multiExpenseItemOf(tag)?.groupId == "meals" || multiExpenseGroupIdOfCategory(tag) == "meals"
            } || tags.isEmpty() && category in setOf("food", "meal")) return PlaceKind.RESTAURANT
        return null
    }

    private fun detectKindWords(text: String): PlaceKind? =
        merchantTerms.entries.firstOrNull { (_, words) -> words.any(text::contains) }?.key

    fun isDiningExpense(entry: LedgerEntry, tags: List<String>): Boolean {
        if (entry.type != EntryType.EXPENSE) return false
        val primaryTag = tags.firstOrNull()
        if (primaryTag == "multi-group:subscriptions" || primaryTag?.startsWith("multi:subscriptions:") == true) {
            return false
        }
        if (isAssistantDining(entry, tags)) return true
        // Store recognition can recover an unclassified meal, but it cannot override a non-food expense.
        return tags.all { it in unspecifiedExpenseTags } &&
            kind(entry, entry.category, tags) in diningPlaceKinds &&
            EntryClassifier.classifyExpense(entry.title) == "other"
    }

    fun matches(entry: LedgerEntry, value: String): Boolean {
        val normalized = normalizePlaceNameForComparison(value)
        val recorded = recordedName(entry).orEmpty()
        return normalizePlaceNameForComparison(recorded).contains(normalized) ||
            normalizePlaceNameForComparison(entry.title).contains(normalized) ||
            listOfNotNull(findName(recorded), findName(entry.title)).any {
                normalizePlaceNameForComparison(it.name) == normalized || findName(value) == it
            }
    }
}

internal data class AssistantMerchantSearch(
    val scopes: List<AssistantQueryScope>,
    val nameIntent: AssistantLedgerNameIntent?,
    val directTotals: Boolean = false,
)

private fun recentMerchantPeriod(today: LocalDate) =
    AssistantQueryPeriod(today.minusDays(29), today, "近30天（含今天）")

/** Only take over simple, clearly identified merchant questions. Complex filters still use the planner. */
internal fun buildAssistantMerchantSearch(
    question: String,
    previousQuestion: String?,
    today: LocalDate,
    merchants: AssistantMerchantIndex,
): AssistantMerchantSearch? {
    val text = normalizeAssistantText(question)
    if (comparisonQuestion.containsMatchIn(text)) return null
    val confirmedName = nameConfirmation.containsMatchIn(text)
    val listing = merchantListQuestion.containsMatchIn(text)
    val continuation = confirmedName && text.startsWith("那") &&
        previousQuestion?.let(merchantLedgerContext::containsMatchIn) == true
    if (!merchantLedgerContext.containsMatchIn(text) && !continuation) return null
    val kind = merchantTerms.entries.singleOrNull { (_, words) -> words.any(text::contains) }?.key
    val mentioned = merchants.mentionedNames(text)
    val directTotals = mentioned.singleOrNull()?.let { merchant ->
        assistantMerchantTotalsSubjects(text).any { merchants.exactName(it) == merchant }
    } == true
    if (!confirmedName && !listing && !directTotals) return null
    if (mentioned.size > 1 || mentioned.isEmpty() && !(kind != null && listing)) return null
    val period = assistantQueryPeriod(question, today)
    if (period.error != null) return null
    val previousPeriod = previousQuestion?.takeIf { confirmedName }?.let { assistantQueryPeriod(it, today) }
    val recent = recentMerchantQuestion.containsMatchIn(text)
    val inheritedRecent = previousQuestion?.let(recentMerchantQuestion::containsMatchIn) == true && confirmedName
    val effective = when {
        period.explicit -> period
        !recent && previousPeriod?.explicit == true && previousPeriod.error == null -> previousPeriod
        recent || inheritedRecent -> recentMerchantPeriod(today)
        else -> period
    }
    val end = minOf(effective.end, today)
    if (effective.start != null && effective.start > end) return null
    val filter = mentioned.singleOrNull()?.asFilter()
        ?: kind?.let { AssistantQueryFilter(AssistantFilterKind.PLACE_KIND, it.value, it.label) }
        ?: return null
    val periodLabel = effective.label.takeIf {
        directTotals && effective.explicit && !it.startsWith("指定")
    }?.removeSuffix("（含今天）")
    val scope = AssistantQueryScope(effective.start, end, AssistantQueryFlow.EXPENSE,
        listOf(filter), emptyList(), false, emptySet(), AssistantQueryOrder.RECENT, 20, periodLabel,
        merchantDiningOnly = filter.kind == AssistantFilterKind.MERCHANT && isAssistantMerchantDiningQuestion(text))
    if (directTotals) return AssistantMerchantSearch(listOf(scope), nameIntent = null, directTotals = true)
    val relatedScope = if (confirmedName && filter.kind == AssistantFilterKind.MERCHANT && (recent || inheritedRecent)) {
        val relatedKind = mentioned.single().kind
        scope.copy(
            include = listOf(AssistantQueryFilter(AssistantFilterKind.PLACE_KIND, relatedKind.value, relatedKind.label)),
            limit = 8,
            merchantDiningOnly = false
        )
    } else null
    return AssistantMerchantSearch(listOfNotNull(scope, relatedScope), AssistantLedgerNameIntent(
        titles = filter.kind == AssistantFilterKind.MERCHANT && listing && assistantLedgerNameIntent(question)?.titles == true,
        shops = true,
        recent = recent || inheritedRecent,
    ))
}

/** The planner can recognize stores absent from the catalog. Keep a verified numeric scope for those as well. */
internal fun verifyPlannedMerchantTotals(
    question: String,
    proposed: AssistantQueryScope,
    today: LocalDate,
): AssistantQueryScope? {
    val text = normalizeAssistantText(question)
    if (proposed.flow != AssistantQueryFlow.EXPENSE || proposed.exclude.isNotEmpty() || proposed.weekdays.isNotEmpty() ||
        proposed.order != AssistantQueryOrder.RECENT || !merchantLedgerContext.containsMatchIn(text)
    ) return null
    val filter = proposed.include.singleOrNull()?.takeIf { it.kind == AssistantFilterKind.MERCHANT } ?: return null
    val name = normalizePlaceNameForComparison(filter.value)
    if (assistantMerchantTotalsSubjects(text).none { normalizePlaceNameForComparison(it) == name }) return null
    val merchantScope = proposed.copy(merchantDiningOnly = isAssistantMerchantDiningQuestion(text))
    val explicit = assistantQueryPeriod(text, today)
    if (explicit.error != null) return null
    val period = when {
        explicit.explicit -> explicit
        recentMerchantQuestion.containsMatchIn(text) -> recentMerchantPeriod(today)
        else -> return merchantScope
    }
    val end = minOf(period.end, today)
    if (period.start != null && period.start > end) return null
    return merchantScope.copy(start = period.start, end = end, periodLabel = period.label.removeSuffix("（含今天）"))
}

package icu.freefeng.singleentry.data

import icu.freefeng.singleentry.recognizedExpenseTags
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

private const val DAY = """(?:今天|今日|昨天|昨日|前天|明天|后天|(?:\d{4}年)?\d{1,2}月\d{1,2}[日号]|\d{4}[-/.]\d{1,2}[-/.]\d{1,2}(?!\d))"""
private const val MONTH = """(?:[上下这]个月|本月|[上下]月|(?:\d{4}年)?\d{1,2}月|\d{4}-\d{2})"""
private const val AMOUNT = """[¥￥]?\s*(?:\d{1,8}|\d{1,3}(?:,\d{3}){1,2})(?:\.\d{1,2})?\s*(?:元|块钱?)?"""
private val dayPrefix = Regex("^($DAY)[的：:\\s]*")
private val scopePrefix = Regex("^(?:$DAY(?:至$DAY)?|$MONTH|这周|本周|上周|今年|去年|最近\\d{1,3}天)[的\\s]*")
private val politePrefix = Regex("""^(?:(?:小橘|请你?|麻烦你?|帮我|替我|给我|我想|我要|我(?=今天|昨天|前天|刚才|收到|支出|花了))[ ,，:：]*)+""")
private val readOnly = Regex(
    """[?？]|[吗么呢]$|不要|不用|无需|别(?:再|帮我|给我)?[记改删动]|不想|不许|不能|不[记删改]|没[有记]|忘记|取消|""" +
        """如何|怎么|为什么|怎样|是否|能否|能不能|要不要|可以|如果|假如|假设|建议|合适|多少|对不对|了吗|""" +
        """已经|记过|记了|删了没|改过|改成了|分析|统计|查[询看]|查一下|查查|看看|哪些|什么|哪[笔条天]|(?<![这那])几[笔次块元]|""" +
        """剩余|剩下|超过|高于|低于|大于|小于|少于|超出|有没有|导出|反馈|标签|分类|标记|归入|归为"""
)
private val addPrefix = Regex("""^(?:记账|记录|补记|记下(?!个月|月|周)|记|增加|添加|新增|加(?=一笔|一条))(?:一下|[一二两三四五六七八九十\d]+笔|一条|个)?[ :：,，]*""")
private val addSuffix = Regex("""[ ,，]*(?:帮我)?(?:记一下|记下来|记录一下|记一笔|记账)$""")
private val partsSeparator = Regex("""[、;；+\n＋]|[，,](?!\s*(?:地点|店铺|商家)|\d{3}(?!\d))|(?<=[元块\d])(?:还有|以及|和)""")
private val amountOnly = Regex(AMOUNT)
private val amountFirst = Regex("""^($AMOUNT)(?![\d.,])\s*的?(.+)$""")
private val incomeWords = Regex("""^(?:收入|收到了?|进账|入账|到账|赚了?)[:：\s]*""")
private val expenseWords = Regex("""^(?:消费|支出|花了|花费|付了|支付了?)[:：\s]*""")
private val unparsedQualifier = Regex(
    """$DAY|$MONTH|\d+(?:月|日|号|元|块|\s+|/\d)|[=，,]|合计|结余|余额|总共|一共|[上本下这]周|(?:周|星期)[一二三四五六日天]|最近|明年|去年"""
)
private val explicitPlace = Regex("""^在(.+?)(?:买了?|吃了?|喝了?|消费了?|花了|支付了?|\s+)(.+)$""")
private val placeSuffix = Regex("""[ ,，]+(?:地点|店铺|商家)[是为在:：\s]*([^，,、;；\n]+)$""")
private val budgetCommand = Regex(
    """^(?:把|将)?(设置|调整|修改|更改|设定)?($MONTH|平均每月|每月平均|平均|每月|默认)?的?(支出预算|消费预算|收入目标|收入预算|预算)""" +
        """(调整|修改|更改|设置|设定|改|调|设|恢复|沿用)?(?:成|为|到|至|使用)?(.+)$"""
)
private val noteCommand = Regex("""^(?:把|将|给)?($DAY)?的?(?:写|加|添加|新增|记录|记|补充|追加)?(?:一条|一个|个)?(?:每日|当天|当日|日)?(?:备注|日记)(?:改成|改为|换成|写上|写为|添加|追加|记录|是|为|一下)?[ :：，,]*(.+)$""")
private val deleteFirst = Regex("""^(?:删除|删掉|移除|删去|删)(.+)$""")
private val deleteLast = Regex("""^(.+?)(?:删除|删掉|移除|删去)$""")
private const val EDIT_FIELD = """(?:名称|名字|标题|项目名|金额|价格|日期|时间|店铺名|店铺|地点|商家|备注)"""
private val changeCommand = Regex(
    """^(.+?)(?:的)?($EDIT_FIELD)?(?:修改为|修改成|调整为|更正为|改成|改为|改到|设为|换成|换为|改名为|改名叫|实际是|其实是|应该是|应该记在|应记在|移到|挪到|记在)(.+)$"""
)
private val changeFirst = Regex("""^(?:修改|调整|更正|更改)(.+?)(?:的)?($EDIT_FIELD)(?:为|到|成)(.+)$""")
private val plural = Regex("""所有|全部|批量|这些|这几笔|那几笔|全?都$""")
private val previousResult = Regex("""显示的|展示的|上面|这些|这组|查询结果|刚查到的|查到的|刚查的|上次查的|刚记的|刚加的|上一笔|刚才|刚刚""")
private val references = Regex("""这[一几]?笔|那[一几]?笔|这条|那条""")
private val quantity = Regex("""([一二两三四五六七八九十]|\d+)笔""")
private val repeats = Regex("""重复(?:记[录账]?|录入)?|多记""")
private val oldAmount = Regex("""(?:[¥￥]?\d{1,8}(?:\.\d{1,2})?(?:元|块钱?))""")
private val genericNouns = Regex("""(?:账目|账单|记录|消费|支出|收入|订单|收支)$""")
private val dayOnly = Regex(DAY)

private fun cents(value: String): Long? {
    if (!amountOnly.matches(value)) return null
    return value.filter { it.isDigit() || it == '.' }.toBigDecimal().movePointRight(2).longValueExact()
        .takeIf { it <= 9_999_999_999L }
}

/** Only parse explicit user input. A proposal carries the exact rows shown for confirmation. */
internal fun assistantEntryCommand(
    question: String,
    entries: List<LedgerEntry>,
    recent: List<LedgerEntry>,
    places: List<Place>,
    preferences: AppPreferences,
    now: Long,
    zone: ZoneId = ZoneId.systemDefault()
): AssistantProposal? {
    val text = question.trim().trimEnd('。', '！', '!').replace(politePrefix, "")
    if (text.isBlank() || text.length > 800 || readOnly.containsMatchIn(text)) return null
    return EntryCommand(question, entries, recent, places, preferences, now, zone).parse(text)
}

private class EntryCommand(
    val question: String,
    val entries: List<LedgerEntry>,
    val recent: List<LedgerEntry>,
    val places: List<Place>,
    val preferences: AppPreferences,
    val now: Long,
    val zone: ZoneId
) {
    val today: LocalDate = date(now)
    private fun date(timestamp: Long) = Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()
    private fun problem(op: AssistantOperation, message: String) =
        AssistantProposal(question, op, "需要核对", message = message)

    fun parse(text: String): AssistantProposal? {
        val compact = text.replace(" ", "")
        if ("预算" in compact || "收入目标" in compact) return budget(compact)
        noteCommand.matchEntire(text)?.let {
            return note(it.groupValues[1], it.groupValues[2], "改成" in text || "改为" in text || "换成" in text)
        }
        val subject = compact.removePrefix("把").removePrefix("将")
        val deletion = deleteFirst.matchEntire(subject) ?: deleteLast.matchEntire(subject)
        if (deletion != null) return delete(deletion.groupValues[1])
        val editText = text.removePrefix("把").removePrefix("将").trim()
        (changeCommand.matchEntire(editText) ?: changeFirst.matchEntire(editText))?.let { return edit(it) }
        val body = text.replace(addSuffix, "")
        val dated = dayPrefix.find(body)
        val rest = body.removePrefix(dated?.value.orEmpty())
        if (body != text && rest.none(Char::isDigit) && rest.isNotBlank()) {
            return note(dated?.groupValues?.get(1).orEmpty(), rest, replace = false)
        }
        val explicit = body != text || addPrefix.containsMatchIn(rest)
        if (!explicit) {
            if (dated == null && !incomeWords.containsMatchIn(rest) && !expenseWords.containsMatchIn(rest)) return null
            if (!Regex("""\d\s*(?:元|块钱?)$""").containsMatchIn(body)) return null
        }
        return add(body, explicit)
    }

    private fun day(value: String): LocalDate? {
        if (value.isBlank()) return today
        if (!dayOnly.matches(value)) return null
        val period = assistantQueryPeriod(value.replace("昨日", "昨天").replace("号", "日"), today)
        return period.start?.takeIf { it == period.end && it <= today && it.year > 0 }
    }

    private fun budget(text: String): AssistantProposal? {
        val (lead, period, field, verb, value) = budgetCommand.matchEntire(text)?.destructured ?: return null
        if (lead.isEmpty() && verb.isEmpty()) return null
        val op = AssistantOperation.BUDGET
        val current = YearMonth.from(today)
        val month = when (period) {
            "平均", "平均每月", "每月平均", "每月", "默认" -> null
            "下月", "下个月" -> current.plusMonths(1)
            "上月", "上个月" -> current.minusMonths(1)
            "本月", "这个月", "" -> current
            else -> assistantQueryPeriod(period, today).start?.takeIf { it.year > 0 }?.let(YearMonth::from)
                ?: return problem(op, "请指定有效的预算月份。")
        }
        val income = field.startsWith("收入")
        val before = when {
            month == null -> if (income) preferences.monthlyIncomeTarget else preferences.monthlyBudget
            income -> preferences.monthlyIncomeTargetByMonth[month.toString()]
            else -> preferences.monthlyBudgetByMonth[month.toString()]
        }?.toBudgetCents()
        val reset = value in setOf("平均值", "平均", "平均预算", "平均收入目标", "平均收入预算", "平均支出预算")
        val after = when {
            reset && month != null -> null
            amountOnly.matches(value) && verb !in setOf("恢复", "沿用") ->
                cents(value) ?: return problem(op, "预算金额超过上限。")
            else -> return problem(op, "请给出金额，最多保留两位小数。也可以让指定月份恢复使用平均值。")
        }
        if (before == after) return problem(op, "这项设置没有变化。")
        val label = (month?.let { "${it.year}年${it.monthValue}月" } ?: "平均") + if (income) "收入目标" else "支出预算"
        return AssistantProposal(question, op, label, budget = AssistantBudgetChange(month, income, before, after))
    }

    private fun note(dateText: String, content: String, replace: Boolean): AssistantProposal {
        val op = AssistantOperation.NOTE
        val target = day(dateText) ?: return problem(op, "请指定今天或之前的有效日期。")
        val notes = entries.filter { it.type == EntryType.NOTE && date(it.timestamp) == target }
        if (notes.size > 1) return problem(op, "当天已有多条备注，请先在每日账目里核对。")
        val old = notes.singleOrNull()
        val text = content.trim()
        if (text.isBlank() || old?.title == text) return problem(op, "请输入新的备注内容。")
        val title = if (old == null || replace) text else old.title + "\n" + text
        val changed = old?.copy(title = title) ?: LedgerEntry(
            title = title, amountCents = 0, type = EntryType.NOTE, category = "note",
            timestamp = clipboardExpenseTimestamp(target, now, 0, zone)
        )
        val action = if (old == null) "添加" else if (replace) "修改" else "追加"
        return AssistantProposal(question, op, "${action}每日备注", listOf(AssistantChange(old, changed)))
    }

    private fun place(value: String): RecognizedPlace {
        val match = places.singleOrNull { it.name.equals(value, true) }
            ?: places.singleOrNull { it.aliases.any { alias -> alias.equals(value, true) } }
        return RecognizedPlace(match?.id?.takeIf { it > 0L }, match?.name ?: value, match?.kind)
    }

    private fun add(body: String, explicit: Boolean): AssistantProposal? {
        val op = AssistantOperation.ADD
        fun invalid() = if (explicit) problem(op, "请逐笔写明项目和正数金额，最多两位小数，例如「记昨天午饭18元，收入工资3000元」。") else null
        val text = body.replace(addPrefix, "")
        var date = today
        val changes = text.split(partsSeparator).mapIndexed { index, raw ->
            var item = raw.trim()
            dayPrefix.find(item)?.let {
                date = day(it.groupValues[1]) ?: return problem(op, "请使用有效日期，不能记到未来。")
                item = item.removePrefix(it.value)
            }
            item = item.replace(addPrefix, "")
            val income = incomeWords.containsMatchIn(item) || Regex("""(?:收入|到账|入账)\s*$AMOUNT$""").containsMatchIn(item)
            val expense = expenseWords.containsMatchIn(item)
            item = item.replace(incomeWords, "").replace(expenseWords, "")
            val suffix = placeSuffix.find(item)
            var selected = suffix?.let { place(it.groupValues[1].trim()) }
            if (suffix != null) item = item.removeSuffix(suffix.value)
            explicitPlace.matchEntire(item)?.let {
                selected = selected ?: place(it.groupValues[1])
                item = it.groupValues[2].let { rest -> if (amountOnly.matches(rest)) it.groupValues[1] + " " + rest else rest }
            }
            if (amountOnly.matches(item)) {
                if (!income && !expense) return invalid()
                item = (if (income) "收入 " else "支出 ") + item
            }
            val parsed = findInlineTitleAmount(item) ?: amountFirst.matchEntire(item)?.let {
                findInlineTitleAmount(it.groupValues[2] + " " + it.groupValues[1])
            } ?: return invalid()
            val title = parsed.title.replace(Regex("""(?:花了|支出|收入|入账|到账|支付了?|消费了?|付了)$"""), "")
                .ifBlank { parsed.title }.trim()
            if (title.length > 80 || unparsedQualifier.containsMatchIn(title)) return invalid()
            val isIncome = income || (!expense && title in setOf("工资", "薪资", "薪水", "奖金", "奖学金"))
            val timestamp = clipboardExpenseTimestamp(date, now, index, zone)
            val entry = if (isIncome) {
                LedgerEntry(title = title, amountCents = parsed.amountCents, type = EntryType.INCOME,
                    category = "income", incomeSource = EntryClassifier.classifyIncome(title), timestamp = timestamp)
            } else {
                val shop = selected ?: PlaceRecognizer.recognize(title, places)
                val row = LedgerEntry(title = title, amountCents = parsed.amountCents, timestamp = timestamp,
                    placeId = shop?.id, placeName = shop?.name)
                row.withExpenseTags(recognizedExpenseTags(row, preferences.multiTagSelectionEnabled, placeKind = shop?.kind))
            }
            AssistantChange(null, entry)
        }
        return AssistantProposal(question, op, "新增 ${changes.size} 笔收支", changes)
    }

    private data class Selection(val rows: List<LedgerEntry>, val chooseOne: Boolean)

    /** Require every qualifier to match. Never turn an unknown name or invalid date into all entries. */
    private fun select(subject: String, duplicates: Boolean = false, preferRecent: Boolean = false): Selection? {
        val multiple = plural.containsMatchIn(subject) || "显示的" in subject || "展示的" in subject
        val count = quantity.find(subject)?.groupValues?.get(1)?.let {
            it.toIntOrNull() ?: ("一二三四五六七八九十".indexOf(it.replace('两', '二')) + 1)
        }
        val type = when {
            subject.endsWith("收入") -> EntryType.INCOME
            subject.endsWith("支出") || subject.endsWith("消费") -> EntryType.EXPENSE
            else -> null
        }
        val scope = subject.replace(plural, "").replace(previousResult, "").replace(references, "")
            .replace(quantity, "").replace(repeats, "").trim('的', '了')
        val range = scopePrefix.find(scope)?.value?.trimEnd('的')
        val period = range?.let {
            assistantQueryPeriod(it.replace("昨日", "昨天").replace("号", "日"), today)
                .takeIf { p -> p.explicit && p.error == null && p.start != null && p.start <= today } ?: return null
        }
        val matchAmount = oldAmount.find(scope)?.let { cents(it.value) ?: return null }
        val term = scope.removePrefix(range.orEmpty()).replace(genericNouns, "")
            .replace(oldAmount, "").trim('的', '在', '「', '」', '“', '”', '"')
        val useRecent = previousResult.containsMatchIn(subject) ||
            (references.containsMatchIn(subject) && (range == null || multiple))
        if (term.isEmpty() && period == null && !useRecent && !duplicates) return null
        val previous = recent.associateBy { it.id }
        val rows = entries.filter { row ->
            row.id > 0L && row.timestamp <= now && row.type != EntryType.NOTE &&
                (type == null || row.type == type) && (matchAmount == null || row.amountCents == matchAmount) &&
                (!useRecent || previous[row.id] == row) &&
                (period == null || date(row.timestamp) in requireNotNull(period.start)..period.end) &&
                (term.isBlank() || row.title.replace(" ", "").equals(term, true) ||
                    row.placeName?.replace(" ", "").equals(term, true) == true)
        }
        if (rows.isEmpty() || (!duplicates && count != null && count != 1 && rows.size != count)) return null
        if (preferRecent && !multiple && range == null && term.isNotBlank() && count == null) {
            // An unqualified correction just after logging a batch refers to that batch first.
            val named = rows.filter { it.title.replace(" ", "").equals(term, true) }
            val latest = named.filter { it == previous[it.id] }
            if (latest.isNotEmpty()) return Selection(latest, latest.size > 1)
            if (named.isNotEmpty()) return Selection(named, named.size > 1)
        }
        return Selection(rows, !multiple && (count ?: 1) == 1 && rows.size > 1)
    }

    private fun delete(subject: String): AssistantProposal {
        val op = AssistantOperation.DELETE
        val duplicates = repeats.containsMatchIn(subject)
        val selected = select(subject, duplicates)
            ?: return problem(op, "没有找到范围和笔数都匹配的账目，请指定日期或项目名称。")
        if (!duplicates) return AssistantProposal(
            question, op, "移到回收站", selected.rows.map { AssistantChange(it, null) }, chooseOne = selected.chooseOne
        )
        // Only propose extras. Different notes, route endpoints, tags or places are distinct purchases.
        val extras = selected.rows.groupBy { row ->
            row.copy(id = 0, timestamp = date(row.timestamp).toEpochDay())
        }.values.flatMap { group ->
            group.sortedWith(compareBy<LedgerEntry> { it.timestamp }.thenBy { it.id }).drop(1)
        }
        if (extras.isEmpty()) return problem(op, "没有找到同日、同名、同金额且其他信息一致的重复记录。")
        return AssistantProposal(
            question, op, "移除疑似重复的收支", extras.map { AssistantChange(it, null) },
            message = "每组保留最早一笔，只列出可能多记的部分。同一天也可能有相同消费，请逐笔确认。"
        )
    }

    private fun edit(match: MatchResult): AssistantProposal {
        val (subject, field, raw) = match.destructured
        val value = raw.trim(' ', '「', '」', '“', '”', '"')
        val namedAmount = if (field.isEmpty() && (value.endsWith("元") || value.endsWith("块") ||
            value.endsWith("块钱") || '¥' in value || '￥' in value)) findInlineTitleAmount(value) else null
        val kind = when (field) {
            "店铺名", "店铺", "地点", "商家" -> "地点"
            "金额", "价格" -> "金额"
            "日期", "时间" -> "日期"
            "备注" -> "备注"
            "" -> when {
                dayOnly.matches(value) || "记在" in match.value || "移到" in match.value || "挪到" in match.value -> "日期"
                namedAmount != null -> "名称"
                (value.isNotEmpty() && value.first() in "¥￥-+.0123456789") || value.endsWith("元") -> "金额"
                else -> "名称"
            }
            else -> "名称"
        }
        val op = if (kind == "地点") AssistantOperation.PLACE else AssistantOperation.EDIT
        if (value.isBlank() || value.length > 300 || Regex("，|,\\D|同时|并且|然后").containsMatchIn(value))
            return problem(op, "请一次修改一个字段，并写明新的$kind。")
        val selected = select(subject.replace(" ", ""), preferRecent = true)
            ?: return problem(op, "找不到对应账目，请指定日期和项目名称，或先查询要修改的账目。")
        if (kind == "名称" && namedAmount != null && selected.rows.any { it.amountCents != namedAmount.amountCents }) {
            return problem(op, "新金额和原账目不同，请分别修改名称和金额。")
        }
        val changes = selected.rows.mapNotNull { old ->
            val updated = when (kind) {
                "金额" -> old.copy(amountCents = cents(value)?.takeIf { it > 0L }
                    ?: return problem(op, "金额应为正数，最多八位整数和两位小数。"))
                "日期" -> {
                    val target = day(value) ?: return problem(op, "请使用有效日期，不能移到未来。")
                    val time = clipboardExpenseTimestamp(target, old.timestamp, 0, zone)
                    old.copy(timestamp = time.coerceAtMost(now))
                }
                "地点" -> {
                    if (old.type != EntryType.EXPENSE) return problem(op, "请选择需要修改地点的支出。")
                    val shop = place(value)
                    old.copy(placeId = shop.id, placeName = shop.name)
                }
                "备注" -> old.copy(note = value)
                else -> old.copy(title = namedAmount?.title ?: value)
            }
            if (old == updated) null else AssistantChange(old, updated)
        }
        if (changes.isEmpty()) return problem(op, if (kind == "名称" && selected.rows.size == 1) {
            "这笔账的名称已经是「${selected.rows.single().title}」，没有重复修改。"
        } else "这些账目的${kind}没有变化。")
        return AssistantProposal(question, op, "修改$kind", changes, chooseOne = selected.chooseOne)
    }
}

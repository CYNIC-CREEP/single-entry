package icu.freefeng.singleentry.data

import java.time.Instant
import java.time.ZoneId

private enum class TagEdit { REPLACE, APPEND, REMOVE }
private val targetVerb = Regex("修改为|修改成|调整为|改成|改为|改到|改回|换成|换为|归入|归到|归为|划入|设为|标记为|标为|添加|追加|加上|加个|加一个|移除|去掉|删掉|删除")
private val batchWords = Regex("全部|所有|一律|统一|批量|全都|都$|这些|这几笔|多笔|每笔")
private val scopeDates = Regex("""(?:\d{4}[-./年])?\d{1,2}月(?:\d{1,2}日)?|\d{4}-\d{2}(?:-\d{2})?|\d{4}年|上上月|上个月|这个月|本月|上月|昨天|前天|今天|今日|本周|上周|这周|上星期|本年|今年|去年|前年""")
private val contextWords = Regex("这些|这几笔|这笔|这一笔|那一笔|那笔|刚才|上面|刚查|刚记|刚加|刚刚|上一笔|查到的|查询结果")
private val commandPrefix = Regex("^(?:(?:请你|请|麻烦|帮我|给我|替我|小橘|把|将|给|对|为)[，,]*)+")
private val rememberLater = Regex("[，,。]?(?:以后|今后|下次|未来|记住)(?:同名|同样|也|都|请|自动|就|按|这样|记|住|处理|分类|沿用|改|吧|了)*$")
private val tagAliases = mapOf(
    "饮品" to "饮品甜品", "饮料" to "饮品甜品", "餐饮" to "正餐主食", "餐食" to "正餐主食",
    "早餐" to "正餐主食", "午餐" to "正餐主食", "晚餐" to "正餐主食", "夜宵" to "正餐主食"
)

internal fun hasTagIntent(text: String): Boolean =
    Regex("标签|分类|标记|归入|归到|归为|划入|归类|收入来源|标为|标成|打上").containsMatchIn(text)

internal fun assistantReadOnlyRequest(text: String): Boolean =
    Regex("不要|别把|别将|别给|别帮|别改|别删|先别|暂不|不用|不想|不准|无需|不需要|不许|禁止|怎么|如何|要不要|是否|应该(?!记在|是)|如果|假如|可以吗|能不能|为什么|已经|改成了|改为了|[?？]|[吗呢么]$").containsMatchIn(text.trim())

private fun resolveTag(text: String, options: List<AssistantTagOption>): AssistantTagOption? {
    // The literal leaf “零食” belongs to pets. Human snacks require a concrete product.
    if (text == "零食" || text == "包装零食") return null
    assistantExactTag(tagAliases[text] ?: text, options)?.let { return it }
    return options.singleOrNull { tag ->
        multiExpenseItemOf(tag.id)?.keywords?.any { it.equals(text, ignoreCase = true) } == true
    }
}

private fun editTags(entry: LedgerEntry, target: String, edit: TagEdit, source: String?): LedgerEntry? {
    if (entry.type == EntryType.INCOME) return if (edit == TagEdit.REPLACE) entry.copy(incomeSource = target) else null
    val tags = entry.withMultiExpenseTags().multiLevelCategories
    val updated = when (edit) {
        TagEdit.APPEND -> tags + target
        TagEdit.REMOVE -> tags - target
        TagEdit.REPLACE -> {
            val from = tags.firstOrNull { it == source || (source != null &&
                multiExpenseItemOf(it)?.groupId?.let(::multiExpenseGroupCategory) == source) } ?: tags.first()
            tags.map { if (it == from) target else it }
        }
    }.distinct()
    return if (updated.isEmpty()) null else entry.withExpenseTags(updated)
}

internal fun assistantTagCommand(
    question: String, entries: List<LedgerEntry>, recent: List<LedgerEntry>, preferences: AppPreferences,
    now: Long, zone: ZoneId = ZoneId.systemDefault()
): AssistantProposal? {
    val text = question.trim().removeSuffix("。").removeSuffix("！").replace(Regex("""\s+"""), "")
        .replace("昨日", "昨天")
    if (assistantReadOnlyRequest(text) || "反馈" in text) return null
    val remember = rememberLater.containsMatchIn(text)
    val command = text.replace(rememberLater, "")
    val verb = targetVerb.find(command) ?: return null
    val subject = command.substring(0, verb.range.first)
    if (Regex("金额|名称|名字|标题(?!包含)|时间|日期|地点|店铺名|备注|预算|目标|改名").containsMatchIn(subject)) return null
    val edit = when (verb.value) {
        "添加", "追加", "加上", "加个", "加一个" -> TagEdit.APPEND
        "移除", "去掉", "删掉", "删除" -> TagEdit.REMOVE
        else -> TagEdit.REPLACE
    }
    val explicitTag = hasTagIntent(command)
    if (!explicitTag && edit != TagEdit.REPLACE) return null
    val target = command.substring(verb.range.last + 1)
        .replace(Regex("^(?:一个|个|标签|分类|为|成|到|：|:)+|(?:的?标签|分类|类目|这类)$"), "")
        .trim('「', '」', '“', '”', '、', '。')
    if (target.isBlank()) return null
    val batch = batchWords.containsMatchIn(subject) || "显示的" in subject || "展示的" in subject
    // “把早餐改为咖啡” specifies a title even though 咖啡 is also a catalog item.
    if (!explicitTag && !batch && !remember && target !in setOf("零食", "包装零食")) return null
    val usesRecent = contextWords.containsMatchIn(subject) || "显示的" in subject || "展示的" in subject ||
        (batch && subject.replace(batchWords, "").replace(commandPrefix, "").isEmpty())
    val expenseOptions = assistantTagOptions(LedgerEntry(title = "", amountCents = 0), preferences)
    val incomeOptions = defaultIncomeSources.map { AssistantTagOption(it.value, it.label) }
    val expenseTarget = resolveTag(target, expenseOptions)
    val incomeTarget = assistantExactTag(target, incomeOptions)
    val snack = target == "零食" || target == "包装零食"
    if (!explicitTag && !snack && target !in tagAliases && target != expenseTarget?.label &&
        target != incomeTarget?.label) return null
    fun issue(message: String) = AssistantProposal(question, AssistantOperation.TAG, "调整标签", message = message)
    if (!snack && expenseTarget == null && incomeTarget == null) {
        if (!explicitTag || !batch && edit == TagEdit.REPLACE) return null
        return issue("没有找到唯一可用的「$target」。请写出大类和具体标签，例如「饮品甜品/奶茶」。")
    }
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val scopedSubject = subject.replace(Regex("(去年|前年|今年)(?=[0-9]{1,2}月)")) { word ->
        val year = today.year - when (word.value) { "去年" -> 1; "前年" -> 2; else -> 0 }
        "${year}年"
    }
    val period = assistantQueryPeriod(scopedSubject, today)
    if (period.error != null || period.start?.isAfter(today) == true) return issue("请确认需要调整的账目日期。")
    val byCategory = Regex("原分类|原标签|分类是|分类为|标签是|标签为|属于|从.+(?:类|标签)").containsMatchIn(subject)
    val specifiesExpense = Regex("(支出|消费)(?:的|账目|账单|标签|分类|全部|都|再)*$").containsMatchIn(subject)
    val specifiesIncome = "收入来源" in subject || Regex("收入(?:的|账目|账单|标签|分类|全部|都)*$").containsMatchIn(subject)
    if (specifiesIncome && specifiesExpense) return issue("请分别调整收入来源和支出标签。")
    val selector = scopedSubject.replace(commandPrefix, "").replace(assistantRollingPeriodExpression, "")
        .replace(scopeDates, "").replace(batchWords, "").replace(contextWords, "")
        .replace(commandPrefix, "").replace("显示的", "").replace("展示的", "")
        .replace(Regex("原(?:分类|标签)(?:为|是)?|分类是|分类为|标签是|标签为|属于|所有|整个账本|改一下|再$|也$|账目|账单|消费记录|主标签|标签|分类|收入来源|店铺为|店铺是|标题包含"), "")
        .trim('的', '把', '给', '将', '从', '里', '中', '下', '这', '笔', '「', '」', '“', '”', '，', ',')
        .removeSuffix("支出").removeSuffix("消费").removeSuffix("收入").trimEnd('的')
    if (usesRecent && recent.isEmpty()) return issue("没有可沿用的账目，请先查账，或写出日期和项目名。")
    if (selector.isEmpty() && !usesRecent && !period.explicit && !batch) return null
    val old = if (byCategory) resolveTag(selector, expenseOptions) ?: assistantExactTag(selector, incomeOptions) else null
    if (byCategory && old == null) return issue("请写清要替换的原分类。")
    val source = if (usesRecent) recent else entries
    val matches = source.filter { entry ->
        if (entry.id <= 0 || entry.type == EntryType.NOTE || entry.timestamp > now) return@filter false
        if (specifiesIncome && entry.type != EntryType.INCOME || specifiesExpense && entry.type != EntryType.EXPENSE)
            return@filter false
        if (entry.type == EntryType.INCOME && incomeTarget == null ||
            entry.type == EntryType.EXPENSE && expenseTarget == null && !snack) return@filter false
        val date = Instant.ofEpochMilli(entry.timestamp).atZone(zone).toLocalDate()
        if (date > period.end || period.start != null && date < period.start) return@filter false
        when {
            old != null -> entry.incomeSource == old.id || entry.type == EntryType.EXPENSE &&
                entry.withMultiExpenseTags().multiLevelCategories.any {
                    it == old.id || multiExpenseItemOf(it)?.groupId?.let(::multiExpenseGroupCategory) == old.id
                }
            selector.isBlank() -> true
            "标题包含" in subject -> entry.title.contains(selector, true)
            "店铺为" in subject || "店铺是" in subject -> entry.placeName.equals(selector, true)
            else -> entry.title.contains(selector, true) || entry.placeName?.contains(selector, true) == true
        }
    }.distinctBy { it.id }
    if (matches.isEmpty()) return issue("没有找到符合条件的账目。请核对日期、项目、店铺和收支类型。")
    if (edit == TagEdit.APPEND && !preferences.multiTagSelectionEnabled)
        return issue("追加标签需要先在「个性化」中开启多标签。")
    val changes = matches.mapNotNull { entry ->
        val id = when {
            snack -> matchingExpenseLeaves(entry.title).singleOrNull { value ->
                val item = multiExpenseItemOf(value)
                item?.groupId == "groceries" && item.label in packagedSnackAliases && expenseOptions.any { it.id == value }
            }
            entry.type == EntryType.EXPENSE -> expenseTarget?.id
            else -> incomeTarget?.id
        } ?: return@mapNotNull null
        val updated = editTags(entry, id, edit, old?.id) ?: return@mapNotNull null
        if (updated == entry) null else AssistantChange(entry, updated)
    }
    if (changes.isEmpty()) return issue(when {
        snack -> "请指定具体的包装零食，例如「日用百货/鸡爪」。已正确分类的账目不会重复修改。"
        edit == TagEdit.REMOVE -> "没有能移除的附加标签。每笔账要保留至少一个标签，可以直接换主标签。"
        else -> "这些账目已经使用了指定的分类，无需重复修改。"
    })
    val single = matches.singleOrNull()
    val directSubject = subject.replace(commandPrefix, "")
    val explicitSingle = Regex("^(?:今天|昨日|昨天|前天|今日)?的?" +
        Regex.escape(selector) + "的?(?:支出|收入|消费)?的?(?:主标签|标签|分类|收入来源)$").matches(directSubject)
    val unambiguous = single != null && explicitSingle && !batch && !byCategory && !snack && !usesRecent &&
        selector.isNotBlank() && single.title.equals(selector, true) &&
        explicitTag && !Regex("不|别|取消|禁止|查|建议|适合|能否|可否|会不会|想知道|试试|是不是").containsMatchIn(command) &&
        (specifiesIncome || specifiesExpense || expenseTarget == null || incomeTarget == null) &&
        target !in tagAliases && target == (if (single.type == EntryType.INCOME) incomeTarget else expenseTarget)?.label
    val canRemember = changes.groupBy { it.after!!.type to normalizedRuleTitle(it.after.title) }.values.all { same ->
        same.map { it.after!!.multiLevelCategories to it.after.incomeSource }.distinct().size == 1
    }
    val action = when (edit) {
        TagEdit.REPLACE -> "更改分类"
        TagEdit.APPEND -> "追加标签"
        TagEdit.REMOVE -> "移除标签"
    }
    val hints = listOfNotNull(
        if (changes.size > 1 && usesRecent) "从上次结果的 ${source.size} 笔中筛选" else null,
        if (changes.size > 1 && period.explicit) "${period.start ?: "最早记录"} 至 ${minOf(today, period.end)}" else null,
        if (matches.size > changes.size) "已略过 ${matches.size - changes.size} 笔无需变更或无法匹配的账目" else null,
        if (snack) "按商品名匹配日用百货中的包装零食" else null,
        tagAliases[target]?.let { "「$target」对应「$it」" },
        if (!canRemember && remember) "同名账目的结果不同，本次不保存同名规则" else null
    )
    return AssistantProposal(question, AssistantOperation.TAG, action, changes, chooseOne = !batch && matches.size > 1,
        message = hints.joinToString("。").ifEmpty { null }, direct = unambiguous, allowRule = canRemember,
        requestRule = remember && canRemember)
}

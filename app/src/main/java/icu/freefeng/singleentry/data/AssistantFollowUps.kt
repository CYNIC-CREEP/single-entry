package icu.freefeng.singleentry.data

import java.time.ZoneId

internal fun assistantCapabilityAnswer(question: String, permission: AssistantPermission): String? {
    val text = question.trim().replace(Regex("[，,。？！!? ]"), "")
    if (text.length > 60 || !Regex("^(?:小橘)?(?:请问|告诉我)?(?:你|小橘)(?:现在|目前|都|能|可以|有|的|还|已经|帮我|为我|替我|会|具体){0,8}(?:哪些权限|什么权限|权限是什么|做什么|做些什么|做哪些事|哪些功能|什么功能|操作哪些账目|操作账本吗|记账吗|帮我记账吗|改账吗|修改账目吗)$")
            .matches(text)) return null
    return when (permission) {
        AssistantPermission.READ_ONLY -> "当前是**仅查询**。我能查账、分析收支，也可以帮你打开导出预览。记账和改账需要在右上角调整权限。"
        else -> "我能帮你**记账、查账、分析消费**，也可以改名称和标签、调预算，或者把查到的记录**导出成文件**。\n\n" +
            (if (permission == AssistantPermission.DIRECT) "明确匹配单笔的标签指令可以直接执行，其他修改会先让你核对。"
            else "改动前我会先让你核对。") + "发「撤销」可以撤回本次打开应用后最近一次操作。"
    }
}

/** A subset of a stale batch must never become the target of “全部”. */
internal fun AssistantChatTurn.operationRows(byId: Map<Long, LedgerEntry>, displayedOnly: Boolean): List<LedgerEntry> {
    if (affected.isNotEmpty()) return affected.map { it.resolve(byId) ?: return emptyList() }
    if (!displayedOnly && evidence.any { it.matchedCount != it.entries.size }) return emptyList()
    return evidence.flatMap { scope ->
        scope.entries.map { it.resolve(byId) ?: return emptyList() }
    }.distinctBy { it.id }
}

private val ordinal = Regex("""第([一二两三四五六七八九十]|\d{1,3})[笔条]""")
private val shortEdit = Regex("""^(?:那就|还是|那|再|然后|继续|帮我|请|就|也)*((?:名字|标题|名称|金额|地点|日期|标签|分类|备注)?(?:修改为|改成|改为|改到|换成|换为|改名为|移到|挪到|设为).+)$""")
private val explainField = Regex(
    """^(?:不对|错了|不是|我)?(?:我)?(?:说的|指的|想改的|要改的|想改|要改|让你改的|是要改|要的是|说)?(?:是|改的|改)?(?:账目|项目)?(名字|名称|标题|分类|标签)(?:不是(?:改|修改)?(?:名字|名称|标题|分类|标签))?[呀啊啦哦]*$"""
)
private val editWords = Regex("修改为|调整为|换成|换为|改为|改成|改名为|改名叫|归为|归入|归到|设为|标为")
private val subjectEnd = Regex("(?:的)?(?:名称|标题|名字|主标签|标签|分类|标记)$")

internal fun useDisplayedRows(question: String) =
    "显示的" in question || "展示的" in question || ordinal.containsMatchIn(question)

/** Keep the original order for “第一笔…，第二笔…”. Only adjacent edits to that same
 * batch can replace a saved revision. An unrelated row or missing reference ends the chain. */
internal fun ordinalBatch(
    question: String, turns: List<AssistantChatTurn>, byId: Map<Long, LedgerEntry>
): List<LedgerEntry>? {
    if (!ordinal.containsMatchIn(question)) return null
    val revisions = mutableMapOf<Long, AssistantChatEntryRef>()
    for (turn in turns.asReversed()) {
        if (turn.affected.isEmpty()) return null
        if (turn.affected.size > 1) {
            val ids = turn.affected.map { it.id }.toSet()
            if (!ids.containsAll(revisions.keys)) return null
            return turn.affected.map { (revisions[it.id] ?: it).resolve(byId) ?: return emptyList() }
        }
        val ref = turn.affected.single()
        revisions.putIfAbsent(ref.id, ref)
    }
    return null
}

internal fun conversationCommand(
    question: String, entries: List<LedgerEntry>, recent: List<LedgerEntry>, places: List<Place>,
    preferences: AppPreferences, now: Long, previous: AssistantChatTurn?, zone: ZoneId = ZoneId.systemDefault()
): AssistantProposal? {
    val text = question.trim().trimEnd('。', '！', '!')
    if (assistantReadOnlyRequest(text)) return null
    fun clarification(message: String) =
        AssistantProposal(question, AssistantOperation.EDIT, "核对账目", message = message)
    fun plan(command: String, selected: List<LedgerEntry>) =
        assistantCommand(command, entries, selected, places, preferences, now, zone)
            ?.copy(question = question, direct = false)

    // A field correction refers to the immediately preceding instruction only. The old words
    // give us the requested value, never authority to replay or silently undo a previous write.
    val field = explainField.matchEntire(text.replace(Regex("""[\s，,。]"""), ""))?.groupValues?.get(1)
    if (field != null && text.trim() != field) {
        val prompt = previous?.question.orEmpty()
        val verb = editWords.find(prompt)
        if (verb == null || previous?.error != null || assistantReadOnlyRequest(prompt))
            return clarification("要改哪一笔？可以说「把今天的早餐名称改为咖啡」。")
        val name = field !in setOf("标签", "分类")
        val requested = prompt.substring(verb.range.last + 1).substringBefore("，").substringBefore(',')
            .trim().trimEnd('。', '！').removeSuffix("标签").removeSuffix("分类").trim('「','」','“','”')
        val value = if (name && requested.endsWith("元")) findInlineTitleAmount(requested)?.title ?: requested else requested
        if (value.isBlank() || value.length > 80 || value.any { it == '\n' })
            return clarification("请再说一下具体要换成什么。")
        if (recent.isEmpty() && (previous?.affected?.isNotEmpty() == true || previous?.evidence?.isNotEmpty() == true))
            return clarification("上一笔记录已变化，请重新指定要修改的账目。")
        val subject = if (recent.isNotEmpty()) "这笔" else prompt.substring(0, verb.range.first)
            .replace(subjectEnd, "").removePrefix("把").removePrefix("将")
        if (subject.isBlank()) return clarification("请告诉我要修改的账目名称。")
        val intended = if (name) "名称" else "标签"
        val proposed = plan("把${subject}${intended}改成$value", recent)
            ?: return clarification("请明确账目和新的$intended。")
        if (!proposed.actionable) return proposed
        return proposed.copy(
            message = if (name) "这次只改名称，保留当前金额和标签。" else "这次只改标签，保留当前名称和金额。",
            chooseOne = proposed.changes.size > 1
        )
    }

    val position = ordinal.find(text)
    if (position != null && Regex("改|换|调整|移到|挪到|删除|删掉|设为|归入|加上|去掉").containsMatchIn(text)) {
        if (ordinal.findAll(text).count() != 1) return clarification("请一次指定一个序号，或明确说要修改全部。")
        val number = position.groupValues[1]
        val index = number.toIntOrNull()?.minus(1) ?: "一二三四五六七八九十".indexOf(number.replace('两', '二'))
        val row = recent.getOrNull(index) ?: return clarification("上次结果中找不到这一笔，请重新指定项目。")
        val scoped = text.replaceRange(position.range, "这笔").removePrefix("再").removePrefix("然后")
        val proposed = plan(scoped, listOf(row))
        if (proposed == null || proposed.changes.any { it.before != row })
            return clarification("请说清要修改这笔账的哪个字段。")
        return proposed
    }
    shortEdit.matchEntire(text)?.let {
        if (recent.isEmpty()) return clarification("请先指定一笔账，再告诉我要改什么。")
        return plan("把这笔" + it.groupValues[1], recent) ?: clarification("请写明新名称、金额或目标标签。")
    }
    val command = text.replace(Regex("^(?:然后|再|接着)(?=把|将)"), "")
    return assistantCommand(command, entries, recent, places, preferences, now, zone)?.let {
        if (it.question == question) it else it.copy(question = question, direct = false)
    }
}

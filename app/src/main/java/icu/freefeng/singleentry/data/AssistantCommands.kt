package icu.freefeng.singleentry.data

import java.time.ZoneId

internal const val ASSISTANT_READ_ONLY = "现在是「仅查询」。如需修改，请在智能助手设置中调整账本操作权限。"

internal fun assistantCommand(
    question: String, entries: List<LedgerEntry>, recent: List<LedgerEntry>, places: List<Place>,
    preferences: AppPreferences, now: Long, zone: ZoneId = ZoneId.systemDefault()
): AssistantProposal? {
    if (question.length !in 1..800 || assistantReadOnlyRequest(question)) return null
    val ordinaryRename = !hasTagIntent(question) && !Regex("全部|所有|批量|这些|以后|记住|统一|这几笔|都改|都换").containsMatchIn(question)
    return if (ordinaryRename) assistantEntryCommand(question, entries, recent, places, preferences, now, zone)
    else assistantTagCommand(question, entries, recent, preferences, now, zone)
        ?: assistantEntryCommand(question, entries, recent, places, preferences, now, zone)
}

/** A model may clarify wording, never authorize or execute a change. */
internal fun requestedOperations(question: String): Set<AssistantOperation> {
    if (assistantReadOnlyRequest(question) || Regex("反馈|查一下|分析|统计|多少|建议|合适|没有|不改|不删|不记|不能").containsMatchIn(question)) return emptySet()
    return buildSet {
        if (!hasTagIntent(question) && Regex("删|移除|清理重复").containsMatchIn(question)) add(AssistantOperation.DELETE)
        if (Regex("改|换|调整|替换|修正|更正|挪|改动|纠正|设为|变成|放到").containsMatchIn(question)) {
            when {
                hasTagIntent(question) -> add(AssistantOperation.TAG)
                Regex("店铺|地点|商家").containsMatchIn(question) -> add(AssistantOperation.PLACE)
                !Regex("预算|收入目标").containsMatchIn(question) -> add(AssistantOperation.EDIT)
            }
        }
        if (Regex("归入|归为|归到|标成|标为|(?:加|删|移除|去掉|补|打上).{0,20}(?:标签|分类)").containsMatchIn(question)) add(AssistantOperation.TAG)
        if (Regex("预算|收入目标").containsMatchIn(question) &&
            Regex("设|调|改|降|提|控制|定|恢复").containsMatchIn(question)) add(AssistantOperation.BUDGET)
        if (Regex("记一|记下|记账|入账|补记|登记|新增|加一|帮我记|花了|付了|收了|进账").containsMatchIn(question)) add(AssistantOperation.ADD)
        if (Regex("备注|日记|记录一下").containsMatchIn(question)) add(AssistantOperation.NOTE)
    }
}

internal fun modelCommandPreview(
    question: String, command: String, entries: List<LedgerEntry>, recent: List<LedgerEntry>,
    places: List<Place>, preferences: AppPreferences, now: Long, zone: ZoneId
): AssistantProposal? {
    val allowed = requestedOperations(question)
    if (allowed.isEmpty() || command.length !in 1..800) return null
    val plan = assistantCommand(command, entries, recent, places, preferences, now, zone) ?: return null
    if (plan.operation !in allowed || !plan.actionable) return null
    // Numbers in an amount or budget may only come from the user's own message.
    val amounts = Regex("""[0-9]+(?:\.[0-9]+)?""").findAll(question.replace(",", "")).mapNotNull {
        it.value.toBigDecimalOrNull()?.movePointRight(2)?.let { value -> runCatching { value.longValueExact() }.getOrNull() }
    }.toSet()
    if (plan.budget?.afterCents?.let { it !in amounts } == true || plan.changes.any { (before, after) ->
        after != null && after.type != EntryType.NOTE && before?.amountCents != after.amountCents && after.amountCents !in amounts
    }) return null
    val message = listOfNotNull("小橘理解为「$command」。请核对后再确认。", plan.message).joinToString("\n")
    return plan.copy(question = question, direct = false, requestRule = false, message = message)
}

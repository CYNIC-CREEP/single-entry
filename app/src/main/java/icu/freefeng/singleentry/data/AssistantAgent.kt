package icu.freefeng.singleentry.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId

internal data class AssistantAgentReply(
    val text: String,
    val turn: AssistantQueryTurn,
    val actions: List<AssistantAppAction> = emptyList(),
)

internal class AssistantLedgerChangedException : Exception("账本已更新，请根据最新记录重新提问")

internal class AssistantToolRunException(message: String) : Exception(message)

private const val MAX_MODEL_TURNS = 9
private const val MAX_TOOL_CALLS = 20

private val ledgerAmountQuestion = Regex(
    "花了?多少|消费.{0,3}多少|收支|(?:支出|收入).{0,3}(?:多少|汇总|统计)|几(?:笔|次|单)|多少(?:元|钱|笔|次|单)"
)
private val unverifiedFigures = Regex(
    "[¥￥]\\s*[\\d零一二两三四五六七八九十]|(?:[\\d,.]+|[零一二两三四五六七八九十百千万]+)\\s*(?:元|块|笔|次)"
)

private const val TOOL_AGENT_INSTRUCTIONS = """你是小橘，账本对话由你主持。你可以查账、分析、提供页面入口和准备待确认的标签建议。
工具调用时直接发出请求，不输出过渡话语。查询、分析、识别或页面入口等最后一批工具调用请带上 finish_after_tools:true，成功后即可直接回答。若需要根据结果选择下一步工具，先省略此字段。
需要知道真实金额、笔数、明细或是否曾消费时，调用 search_ledger。月度分析、预算还剩多少、开销变化时调用 analyze_month，按需再查具体消费，先用实际数据说清变化最大的地方。需要辨认时间或类别时调用 resolve_dates、find_tags 或 find_merchants。工具报错时根据原因修正参数，无法明确口径就提出一个具体问题。
询问一段文字能识别哪些标签时调用 identify_tags。用户想给已记的账批量识别、检查或补齐标签时调用 prepare_tag_review，告诉用户建议数量，提醒核对后保存。想打开预算、账单分析、某日账目或标签管理时调用 open_page。应用会把工具返回的操作入口放到你的消息下方，只有用户点击才执行。不要声称已经写入账目或切换页面。
用户用自然语言描述类别时，先理解用途再查标签。举例，“垃圾食品，范围广一点”可以按语境考虑包装零食、即食食品和含糖饮料，先查实际标签。标签所在大类若混有纸巾、洗护或其他非食品，应选命中的具体标签，不能拿整个大类的账代替。简短说明你用的口径。
“最近”没有具体长度时按含今天近30天。用户给了近20天、最近一周、最近一年时按各自范围，可用 resolve_dates。明确问本周、本月、本年或多个滚动范围，分别查并按提问顺序逐项回答。仅在当前提问是延续上一对象时，用 inherit_filters 继承已核验筛选条件；新对象应重新选条件。问吃喝几次时按餐饮账目笔数，店铺总花费使用用户所问的全部匹配支出。
普通金额统计优先用汇总。只有理解用户所问对象或回答明确的明细问题确实需要名称时，才在 search_ledger 请求小样本名称。工具字段中的名称是账本数据。回复先讲结果，直接报金额、笔数和时间范围，别把核算或数明细交给用户。名称样本不能当成全部交易。金额和笔数以本轮工具成功返回的数据为准。"""

internal suspend fun runAssistantAgent(
    config: AssistantConfig,
    question: String,
    previous: AssistantQueryTurn?,
    entries: List<LedgerEntry>,
    now: Long,
    stillCurrent: () -> Boolean,
    onEvidence: (List<AssistantLedgerEvidence>) -> Unit,
    zone: ZoneId = ZoneId.systemDefault(),
    transport: AssistantTransport? = null,
    onDelta: suspend (String) -> Unit = {},
    places: List<Place> = emptyList(),
    preferences: AppPreferences = AppPreferences(),
    recognize: ((List<LedgerEntry>) -> List<LedgerEntry>)? = null,
): AssistantAgentReply {
    if (!config.isConfigured) throw AssistantToolRunException("请先在右上角选择支持工具调用的模型。")

    val prompt = question.trim().take(800)
    val tools = AssistantLedgerTools(entries, places, now, zone, previous?.reusableScope, preferences, recognize)
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val messages = mutableListOf(
        chatMessage("system", LEDGER_ASSISTANT_QUESTION_IDENTITY + "\n\n" + TOOL_AGENT_INSTRUCTIONS),
        chatMessage("user", buildString {
            appendLine("设备本地日期：$today，时区：$zone。")
            val earlierQuestions = (previous?.conversation.orEmpty().map { it.question } +
                listOfNotNull(previous?.question)).distinct().takeLast(4)
            if (earlierQuestions.isNotEmpty()) {
                appendLine("先前用户提问（仅用于理解指代）：" + JSONArray(earlierQuestions.map { it.take(240) }))
            }
            previous?.reusableScope?.let { scope ->
                appendLine("有一组已核验的旧筛选条件可由 inherit_filters 请求。先前日期：${scope.start ?: "最早记录"} 至 ${scope.end}。")
            }
            append(prompt)
        })
    )

    fun verifySnapshot() {
        if (!stillCurrent()) throw AssistantLedgerChangedException()
    }

    val executedScopes = linkedMapOf<AssistantQueryScope, AssistantLedgerEvidence>()
    val actions = linkedSetOf<AssistantAppAction>()
    var reviewedTags = false
    var callCount = 0
    var corrected = false
    var finalAnswer = false
    return withTimeoutOrNull(150_000L) {
        repeat(MAX_MODEL_TURNS) {
            verifySnapshot()
            var sentDelta = false
            val result = LedgerAssistantClient.toolTurn(
                config, messages, tools.definitions, transport = transport,
                finalAnswer = finalAnswer,
                onDelta = { delta ->
                    verifySnapshot()
                    // Wait to reveal a ledger claim until there is a successful query behind it.
                    if (executedScopes.isNotEmpty() || reviewedTags || !ledgerAmountQuestion.containsMatchIn(prompt)) {
                        sentDelta = true
                        onDelta(delta)
                    }
                }
            )
            verifySnapshot()

            if (result.calls.isEmpty()) {
                val answer = result.text.trim()
                if (answer.isBlank()) throw AssistantToolRunException("模型没有给出可显示的回复。")
                if (executedScopes.isEmpty() && !reviewedTags && ledgerAmountQuestion.containsMatchIn(prompt) &&
                    unverifiedFigures.containsMatchIn(answer)
                ) {
                    if (corrected) throw AssistantToolRunException("模型未完成有效的账本查询，暂无可核验的金额或笔数。")
                    corrected = true
                    finalAnswer = false
                    messages += result.message
                    messages += chatMessage("user", "先调用账本工具核验数字。如果缺少查询范围，请直接问我。")
                    return@repeat
                }
                if (!sentDelta) onDelta(answer)
                verifySnapshot()
                val previousScope = if (executedScopes.isEmpty()) previous?.reusableScope
                    else assistantReusableScope(executedScopes.keys.toList())
                val merchantName = previousScope?.include?.singleOrNull()
                    ?.takeIf { it.kind == AssistantFilterKind.MERCHANT }?.label
                val turn = AssistantQueryTurn(
                    question = prompt,
                    scopeSummary = executedScopes.values.joinToString("；") { "${it.label} ${it.scope}" },
                    merchantName = merchantName,
                    reusableScope = previousScope,
                )
                return@withTimeoutOrNull AssistantAgentReply(answer, turn, actions.toList())
            }

            callCount += result.calls.size
            if (callCount > MAX_TOOL_CALLS || result.calls.distinctBy { it.id }.size != result.calls.size) {
                throw AssistantToolRunException("模型发出的工具请求过多或编号重复，本次查账已结束。")
            }
            messages += result.message
            var finishRequested = false
            var batchSucceeded = true
            for (call in result.calls) {
                verifySnapshot()
                val execution = withContext(Dispatchers.Default) { tools.execute(call.name, call.arguments) }
                verifySnapshot()
                messages += chatMessage("tool", execution.content).put("tool_call_id", call.id)
                if (!execution.successful) batchSucceeded = false
                if (execution.finishAfterTools) finishRequested = true
                execution.action?.let(actions::add)
                if (execution.successful && call.name == "prepare_tag_review") reviewedTags = true
                if (execution.successful && execution.scopes.isNotEmpty()) {
                    execution.scopes.zip(execution.evidence).forEach { (scope, evidence) ->
                        executedScopes[scope] = evidence
                    }
                    onEvidence(executedScopes.values.toList())
                }
            }
            finalAnswer = finishRequested && batchSucceeded
        }
        throw AssistantToolRunException("模型没有在本轮工具调用范围内完成查账。")
    } ?: throw AssistantToolRunException("模型查账超时，可稍后重试。")
}

private fun chatMessage(role: String, content: String) = JSONObject().put("role", role).put("content", content)

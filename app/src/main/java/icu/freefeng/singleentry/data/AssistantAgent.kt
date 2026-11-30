package icu.freefeng.singleentry.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId

private val everydayLedgerQuestion = Regex("花了多少|花了.*钱|支出.*多少|收入.*多少|结余.*多少|几笔")
private val plainToneRequest = Regex("别加|不用表情|不加表情|不要.*(?:表情|颜文字|emoji)|不带表情|严肃")
private val difficultLedgerTopic = Regex("欠款|负债|逾期|失业|焦虑|活不下去|超支|破产|受骗|被盗|住院|大病|罚款")
private val replyDecoration = Regex("[✨❤☺☆▽ᴗ✧]")

/** Keep numbers from a verified answer intact, even with terse backend models. */
internal fun warmRoutineLedgerAnswer(question: String, answer: String): String {
    val text = answer.trim()
    if (text.isEmpty() || text.length > 160 || text.startsWith('{') || text.startsWith('[') ||
        !everydayLedgerQuestion.containsMatchIn(question) ||
        plainToneRequest.containsMatchIn(question.lowercase()) ||
        difficultLedgerTopic.containsMatchIn(question + text) ||
        replyDecoration.containsMatchIn(text) || text.codePoints().anyMatch { it in 0x1F000..0x1FAFF }
    ) return answer
    val accent = if (question.contains("分类") || question.contains("明细")) "(´▽｀)" else "🍊"
    return "$text $accent"
}

internal data class AssistantAgentReply(
    val text: String,
    val local: Boolean,
    val turn: AssistantQueryTurn
)

internal class AssistantLedgerChangedException : Exception("账本已更新，请根据最新记录重新提问")

internal suspend fun runAssistantAgent(
    config: AssistantConfig,
    question: String,
    previous: AssistantQueryTurn?,
    entries: List<LedgerEntry>,
    preferences: AppPreferences,
    now: Long,
    stillCurrent: () -> Boolean,
    onEvidence: (List<AssistantLedgerEvidence>) -> Unit,
    zone: ZoneId = ZoneId.systemDefault(),
    transport: AssistantTransport? = null
): AssistantAgentReply {
    val prompt = question.trim().take(800)
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    fun verifySnapshot() {
        if (!stillCurrent()) throw AssistantLedgerChangedException()
    }
    suspend fun askModel(context: String): String {
        verifySnapshot()
        val query = AssistantLedgerQuery(context + previous.conversationContext(), directAnswer = null)
        val answer = if (transport == null) LedgerAssistantClient.answerQuestion(config, prompt, query)
        else LedgerAssistantClient.answerQuestion(config, prompt, query, transport)
        verifySnapshot()
        return answer
    }
    fun continuedTurn(): AssistantQueryTurn = previous?.let { prior ->
        prior.copy(
            verifiedFacts = "",
            continuesQuery = prior.verifiedFacts.isNotBlank() || prior.continuesQuery,
            conversation = emptyList()
        )
    } ?: AssistantQueryTurn(prompt)

    suspend fun localReply(reason: String): AssistantAgentReply {
        val local = withContext(Dispatchers.Default) {
            buildAssistantLedgerQuery(entries, preferences, prompt, "", now, zone)
        }
        verifySnapshot()
        // An unrecognized scope may have broadened to all transactions. Only
        // present the legacy exact numbers/rows when the question has a known target.
        val showEntries = !local.clarificationOnly && (local.directAnswer != null ||
            local.hasSpecificSelector && local.matchingPeriodLabel == "最近记录" && !Regex("和|及|与|并").containsMatchIn(prompt))
        val summary = local.directAnswer ?: if (showEntries) {
            if (local.matchingEntries.isEmpty()) "本机没有找到符合条件的已记账目。" else "本机找到的账目可在下方查看。"
        } else "可先用明确日期和分类查账，例如“本月高铁花了多少？”"
        if (showEntries && local.matchingEntries.isNotEmpty()) onEvidence(listOf(
            AssistantLedgerEvidence(local.matchingPeriodLabel, "本机匹配", "", local.matchingEntries, local.matchedCount)
        ))
        return AssistantAgentReply("$reason\n$summary", local = true,
            turn = AssistantQueryTurn(
                prompt, if (showEntries) local.matchingPeriodLabel else "",
                verifiedFacts = local.context.takeIf { local.directAnswer != null && it.length <= 20_000 }.orEmpty()
            ))
    }

    if (isAssistantCourtesy(prompt)) {
        val reply = if (normalizeAssistantText(prompt) in setOf("你好", "你好小橘", "嗨")) "你好，我是小橘 🍊" else "好呀，有需要再叫我 🍊"
        return AssistantAgentReply(reply, local = !config.isConfigured, turn = continuedTurn())
    }
    if (canReuseAssistantQuery(prompt, previous)) {
        verifySnapshot()
        if (!config.isConfigured) {
            return AssistantAgentReply("刚才的核算结果可以在上方查看。连接模型后，小橘可以继续解读。", local = true, turn = continuedTurn())
        }
        val cached = requireNotNull(previous)
        val reply = try {
            askModel(
                "以下是本机在同一账本快照上已经核验的汇总。本轮沿用这些结果，无需重新搜索。" +
                    "\n当时的问题：${cached.question}\n查询范围：${cached.scopeSummary}\n${cached.verifiedFacts}" +
                    "\n仅用这些事实回答当前追问。需要预算、人数、地区等未提供的基准时，简短说明限制。"
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (stale: AssistantLedgerChangedException) {
            throw stale
        } catch (_: Exception) {
            return AssistantAgentReply("模型暂未回复，刚才的核算结果仍可在上方查看。", local = true, turn = continuedTurn())
        }
        return AssistantAgentReply(reply, local = false, turn = continuedTurn())
    }
    if (!config.isConfigured) return localReply("模型尚未连接，当前使用本机查询。")
    val plan = try {
        if (transport == null) LedgerAssistantClient.planQuestion(config, prompt, today, previous)
        else LedgerAssistantClient.planQuestion(config, prompt, today, previous, transport)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        val reason = when (failure) {
            is AssistantServiceException -> when (failure.statusCode) {
                401, 403 -> "模型接口认证失败，请检查 API Key 和模型权限。"
                429 -> "模型接口限流或额度不足，请稍后重试。"
                else -> "模型查询失败（HTTP ${failure.statusCode}），可检查连接设置。"
            }
            is java.net.SocketTimeoutException -> "模型查询超时，可稍后重试。"
            else -> "模型暂时不可用，可检查网络及连接设置。"
        }
        return localReply(reason)
    }
    verifySnapshot()
    return when (plan) {
        null -> localReply("模型没有返回可执行的查询，可换个说法或尝试其他模型。")
        is AssistantQueryPlan.Clarify -> AssistantAgentReply(plan.message, local = false,
            turn = AssistantQueryTurn(prompt, clarification = plan.message))
        AssistantQueryPlan.Chat -> {
            val context = "本轮未读取账本。只回答普通使用问题或说明需要哪些查账条件，不编造任何金额、笔数或明细。"
            AssistantAgentReply(askModel(context), local = false, turn = continuedTurn())
        }
        is AssistantQueryPlan.Search -> {
            val evidence = withContext(Dispatchers.Default) { runAssistantLedgerTool(plan.scopes, entries, now, zone) }
            verifySnapshot()
            onEvidence(evidence.evidence)
            val context = evidence.facts +
                "\n逐笔来源仅在手机下方显示。可做有依据的解读，不能声称看过具体账目名称；分别解读多组查询，不相加重叠范围。"
            val turn = AssistantQueryTurn(
                prompt, evidence.scopeSummary, verifiedFacts = evidence.facts.takeIf { it.length <= 20_000 }.orEmpty()
            )
            val answer = try {
                askModel(context)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (stale: AssistantLedgerChangedException) {
                throw stale
            } catch (_: Exception) {
                return AssistantAgentReply("模型暂未完成回复。下方是已核验的本机查询结果，可直接查看。", local = true, turn = turn)
            }
            verifySnapshot()
            AssistantAgentReply(warmRoutineLedgerAnswer(prompt, answer), local = false, turn = turn)
        }
    }
}

package icu.freefeng.singleentry.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId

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
    transport: AssistantTransport? = null,
    streamTransport: AssistantStreamTransport? = null,
    onDelta: suspend (String) -> Unit = {},
    places: List<Place> = emptyList(),
): AssistantAgentReply {
    val prompt = question.trim().take(800)
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val merchants = AssistantMerchantIndex(places)
    val merchantSearch = withContext(Dispatchers.Default) {
        buildAssistantMerchantSearch(prompt, previous?.question, today, merchants)
    }
    val nameIntent = merchantSearch?.nameIntent ?: assistantLedgerNameIntent(prompt)
    fun verifySnapshot() {
        if (!stillCurrent()) throw AssistantLedgerChangedException()
    }
    suspend fun askModel(context: String): String {
        verifySnapshot()
        val query = AssistantLedgerQuery(context + previous.conversationContext(), directAnswer = null)
        val deliver: suspend (String) -> Unit = { delta ->
            verifySnapshot()
            onDelta(delta)
        }
        val answer = if (streamTransport == null) LedgerAssistantClient.streamAnswer(config, prompt, query, onDelta = deliver)
        else LedgerAssistantClient.streamAnswer(config, prompt, query, streamTransport, onDelta = deliver)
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
            buildAssistantLedgerQuery(entries, prompt, "", now, zone)
        }
        verifySnapshot()
        // An unrecognized scope may have broadened to all transactions. Only
        // present the legacy exact numbers/rows when the question has a known target.
        val showNames = nameIntent != null && (local.hasSpecificSelector || local.hasExplicitPeriod || nameIntent.recent)
        val showEntries = !local.clarificationOnly && (showNames || local.directAnswer != null ||
            local.hasSpecificSelector && local.matchingPeriodLabel == "最近记录" && !Regex("和|及|与|并").containsMatchIn(prompt))
        val details = nameIntent?.takeIf { showEntries && showNames }?.let { intent ->
            withContext(Dispatchers.Default) { assistantLedgerNamesReply(local.matchingEntries, intent, merchants) }
        }
        verifySnapshot()
        val summary = details ?: local.directAnswer ?: if (showEntries) {
            if (local.matchingEntries.isEmpty()) "我在账本里没找到这类记录。" else "查到的几笔我放在下面了。"
        } else "带上时间和想查的东西就好，比如“本月高铁花了多少？”"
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
        val reply = when {
            prompt.startsWith("你好") || prompt.startsWith("嗨") -> "嗨，我是小橘。今天想查点什么？"
            prompt.startsWith("晚安") -> "晚安，账明天再慢慢理。"
            prompt.startsWith("谢") || prompt.startsWith("感谢") -> "不客气，想查别的再叫我。"
            else -> "好，想再看看哪笔就告诉我。"
        }
        return AssistantAgentReply(reply, local = !config.isConfigured, turn = continuedTurn())
    }
    if (nameIntent == null && canReuseAssistantQuery(prompt, previous)) {
        verifySnapshot()
        if (!config.isConfigured) {
            return AssistantAgentReply("刚才算的结果还在上面。等模型接上了，我可以接着帮你看。", local = true, turn = continuedTurn())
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
        } catch (failure: Exception) {
            return AssistantAgentReply(
                failedAssistantStream(failure, "刚才算的结果还在上面。"),
                local = true,
                turn = continuedTurn()
            )
        }
        return AssistantAgentReply(reply, local = false, turn = continuedTurn())
    }
    if (!config.isConfigured && merchantSearch == null) return localReply("模型还没连上，我先查手机上的账。")
    val plan = merchantSearch?.let { AssistantQueryPlan.Search(it.scopes) } ?: try {
        if (transport == null) LedgerAssistantClient.planQuestion(config, prompt, today, previous)
        else LedgerAssistantClient.planQuestion(config, prompt, today, previous, transport)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        val reason = when (failure) {
            is AssistantServiceException -> when (failure.statusCode) {
                401, 403 -> "模型没通过验证，看看 API Key 和模型权限吧。我先查手机上的账。"
                429 -> "模型那边暂时限流或额度不够，我先查手机上的账。"
                else -> "模型请求没成功（HTTP ${failure.statusCode}）。我先查手机上的账。"
            }
            is java.net.SocketTimeoutException -> "等了一会儿，模型还没回。我先查手机上的账。"
            else -> "这次没连上模型，我先查手机上的账。"
        }
        return localReply(reason)
    }
    verifySnapshot()
    return when (plan) {
        null -> localReply("模型这次没给出能用的查账条件，我先试着在手机上帮你找。")
        is AssistantQueryPlan.Clarify -> AssistantAgentReply(plan.message, local = false,
            turn = AssistantQueryTurn(prompt, clarification = plan.message))
        AssistantQueryPlan.Chat -> {
            val context = "本轮未读取账本。只回答普通使用问题或说明需要哪些查账条件，不编造任何金额、笔数或明细。"
            try {
                AssistantAgentReply(askModel(context), local = false, turn = continuedTurn())
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (stale: AssistantLedgerChangedException) {
                throw stale
            } catch (failure: Exception) {
                localReply(failedAssistantStream(failure, "我先查手机上的账。"))
            }
        }
        is AssistantQueryPlan.Search -> {
            val evidence = withContext(Dispatchers.Default) {
                runAssistantLedgerTool(plan.scopes, entries, now, zone, nameIntent, merchants)
            }
            verifySnapshot()
            onEvidence(evidence.evidence)
            val correctionContext = if (merchantSearch != null && plan.scopes.size == 2) {
                "\n第一组是用户提到的店，第二组是同一日期范围内同类店铺。" +
                    "先回答有没有记到该店和它最新的匹配日期，再结合第二组判断近期记录。"
            } else ""
            val context = evidence.facts + evidence.nameFacts + correctionContext +
                "\n逐笔详情在手机下方显示。仅使用本轮提供的名称，字段为空时说明没有这类已记名称。" +
                "分别解读多组查询，不相加重叠范围。"
            val turn = AssistantQueryTurn(
                prompt, evidence.scopeSummary, verifiedFacts = evidence.facts.takeIf { it.length <= 20_000 }.orEmpty()
            )
            fun localSearchReply(): String {
                val rows = if (merchantSearch != null) evidence.evidence.first().entries
                    else evidence.evidence.flatMap { it.entries }.distinctBy { it.id }
                val details = nameIntent?.let { assistantLedgerNamesReply(rows, it, merchants) }
                if (merchantSearch == null) return details ?: "我查到的结果放在下面了。"
                val scope = evidence.evidence.first()
                if (scope.matchedCount == 0) return "${scope.label}，账本里没有符合这次条件的记录。"
                val latestDate = rows.firstOrNull()?.let { Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() }
                return "${scope.label}查到 ${scope.matchedCount} 笔${latestDate?.let { "，最新一笔在 $it" }.orEmpty()}。" + details.orEmpty()
            }
            if (!config.isConfigured) {
                return AssistantAgentReply(localSearchReply(), local = true, turn = turn)
            }
            val answer = try {
                askModel(context)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (stale: AssistantLedgerChangedException) {
                throw stale
            } catch (failure: Exception) {
                verifySnapshot()
                return AssistantAgentReply(
                    failedAssistantStream(failure, localSearchReply()),
                    local = true,
                    turn = turn
                )
            }
            verifySnapshot()
            AssistantAgentReply(answer, local = false, turn = turn)
        }
    }
}

private fun failedAssistantStream(failure: Exception, localMessage: String): String {
    val reason = if (failure is AssistantStreamException && failure.unsupported) {
        "这个模型没有提供流式回复。"
    } else {
        "模型的流式回复没能完成。"
    }
    return reason + localMessage
}

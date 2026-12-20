package icu.freefeng.singleentry.data

import android.content.Context
import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileNotFoundException
import java.security.MessageDigest
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal const val ASSISTANT_INTERRUPTED_CHAT = "这条提问还未完成，可以重新发送。"
internal const val ASSISTANT_CONTEXT_PAIRS = 8

internal fun assistantChatDay(timestamp: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate().toString()

internal data class AssistantChatDay(val day: String, val turns: List<AssistantChatTurn>) {
    fun previousQuestion(contextKey: String, conversationKey: String? = null): AssistantQueryTurn? {
        val history = turns.asReversed().asSequence()
            .filter { turn -> turn.error == null && !turn.answer.isNullOrBlank() &&
                !containsAssistantDsml(turn.answer) && !containsAssistantDsml(turn.question) &&
                (turn.contextKey == contextKey || (conversationKey != null && turn.conversationKey == conversationKey))
            }
        val compatible = history.filter { it.followUp != null }
        val recent = history.mapNotNull { turn ->
            if (turn.followUp == null) {
                // A local operation may contain private titles, notes or feedback. Only retain its outcome.
                if (turn.affected.isEmpty()) return@mapNotNull null
                return@mapNotNull AssistantConversationPair("本机账目操作", "已处理 ${turn.affected.size} 笔，详情保留在本机。")
            }
            val original = if (isAssistantResume(turn.question)) turn.followUp.question else turn.question
            val reply = when {
                assistantLedgerNameIntent(original) != null -> "这一轮查过名称。具体名称需按当前范围重新查询。"
                turn.contextKey != contextKey && (turn.local || turn.evidence.isNotEmpty() ||
                    turn.followUp.reusableScope != null || turn.followUp.scopeSummary.isNotBlank()) ->
                    "账本已更新，涉及金额和笔数时请重新查账。"
                else -> turn.answer.orEmpty().take(360)
            }
            AssistantConversationPair(original.take(240), reply)
        }.take(ASSISTANT_CONTEXT_PAIRS).toList().asReversed()
        if (history.firstOrNull()?.let { it.followUp == null && it.affected.isNotEmpty() } == true) {
            return AssistantQueryTurn("本机账目操作", conversation = recent)
        }
        val latestChat = compatible.firstOrNull() ?: return null
        val date = LocalDate.parse(day)
        // An earlier version saved some missed date-only follow-ups as empty queries.
        val newest = compatible.dropWhile { turn ->
            val query = requireNotNull(turn.followUp)
            isAssistantCourtesy(turn.question) || turn.local && query.reusableScope == null && query.merchantName == null &&
                query.scopeSummary.isBlank() && query.verifiedFacts.isBlank() &&
                assistantDateFollowUpPeriods(turn.question, date) != null
        }.firstOrNull() ?: latestChat
        val latest = requireNotNull(newest.followUp)
        val restoredFacts = if (newest.contextKey != contextKey) "" else if (latest.continuesQuery && latest.verifiedFacts.isBlank()) {
            compatible.filter { it.contextKey == contextKey }.mapNotNull { it.followUp }.firstOrNull {
                it.question == latest.question && it.scopeSummary == latest.scopeSummary && it.verifiedFacts.isNotBlank()
            }?.verifiedFacts.orEmpty()
        } else latest.verifiedFacts
        return latest.copy(verifiedFacts = restoredFacts, conversation = recent, continuesQuery = restoredFacts.isNotBlank())
    }
}

internal data class AssistantChatTurn(
    val id: String,
    val question: String,
    val answer: String? = null,
    val error: String? = null,
    val local: Boolean = false,
    val evidence: List<AssistantChatEvidence> = emptyList(),
    val followUp: AssistantQueryTurn? = null,
    val contextKey: String = "",
    val conversationKey: String = "",
    val actions: List<AssistantAppAction> = emptyList(),
    // IDs + revisions only. Do not persist a runnable mutation or an extra copy of the ledger.
    val affected: List<AssistantChatEntryRef> = emptyList(),
)

private val resumeWords = Regex(
    "(?:请|麻烦|帮我|小橘)*(?:继续(?:回答|查账|查询|查|说|刚才的问题|回答上一个问题)?|接着(?:回答|查|说)|重试|再试一次|再查一次|再查一下|重新(?:回答|查账|查询|查一下|算一下))(?:吧|一下)?"
)

internal fun isAssistantResume(question: String): Boolean =
    question.length <= 36 && resumeWords.matches(question.replace(Regex("""[\s，,。！!？?]"""), ""))

internal data class AssistantResumedQuery(val question: String, val previous: AssistantChatTurn?)

/** Input must be the selected day's turns. Skip only repeated retry phrases, never another topic.
 * A failed answer has no trustworthy facts, but its original user question is still useful. */
internal fun resumeAssistantQuery(turns: List<AssistantChatTurn>): AssistantResumedQuery? {
    val index = turns.indexOfLast { !isAssistantResume(it.question) }
    val source = turns.getOrNull(index) ?: return null
    val question = source.question.trim()
    if (question.isBlank() || plainAssistantChat(question) || containsAssistantDsml(question) ||
        source.affected.isNotEmpty() || source.actions.isNotEmpty() ||
        requestedOperations(question).isNotEmpty() || assistantLedgerAction(question) != null ||
        Regex("撤销|撤回|回收站|删除|删掉|修改|改成|改为|换成|设为|记一笔|添加|反馈|打开|生成文件|导出|另存|分享|上传").containsMatchIn(question)
    ) return null
    val prior = turns.getOrNull(index - 1)?.takeIf {
        it.error == null && !containsAssistantDsml(it.answer.orEmpty()) &&
            it.affected.isEmpty() && it.followUp?.reusableScope != null
    }
    if (source.followUp?.reusableScope == null && !wantsBillRows(question) &&
        !Regex("查询|查账|查找|查一下|统计|分析|消费|花费|开销|收支|账单|账目|明细|支出|收入|多少钱|花了?多少|几笔|多少笔|预算").containsMatchIn(question) &&
        !(prior != null && Regex("上月|上个月|本月|这周|上周|今天|昨天|呢[?？]?$").containsMatchIn(question))
    ) return null
    return AssistantResumedQuery(question, prior)
}

/** Hide malformed replies from older builds without rewriting the user's conversation files. */
internal fun AssistantChatTurn.visibleAssistantAnswer(): String? =
    if (containsAssistantDsml(answer.orEmpty())) "这次提问没有完成，可以重新发送。" else answer

/** Reconcile build 86 fast-food cards for display and selection only. Keep the saved day intact.
 * Never add later transactions or silently offer a stale subset for an edit or export. */
internal fun AssistantChatTurn.withCurrentFoodSelection(
    entries: Map<Long, LedgerEntry>, merchants: AssistantMerchantIndex
): AssistantChatTurn {
    if (!local || error != null) return this
    val scope = followUp?.reusableScope ?: return this
    if (scope.include.singleOrNull()?.kind != AssistantFilterKind.FAST_FOOD) return this
    val card = evidence.singleOrNull() ?: return this
    val kept = card.entries.filterNot { ref ->
        entries[ref.id]?.let { isAssistantFastFoodExcluded(it, merchants) } == true
    }
    if (kept.size == card.entries.size) return this
    val rows = card.entries.mapNotNull { it.resolve(entries) }
    if (rows.size != card.entries.size || rows.size != card.matchedCount) {
        return copy(answer = "这组账单已有变化，请重新查询。", evidence = emptyList())
    }
    val keepIds = kept.mapTo(mutableSetOf()) { it.id }
    val result = AssistantBillList(card.label, rows.filter { it.id in keepIds }, scope)
    val cards = if (kept.isEmpty()) emptyList() else listOf(card.copy(
        entries = kept, matchedCount = kept.size, summary = assistantBillSummary(result.entries)
    ))
    return copy(answer = friendlyAssistantReply(result.reply(), question), evidence = cards)
}

/** Existing ledger rows are linked by ID and revision, with no duplicate copy of their details. */
internal data class AssistantChatEntryRef(val id: Long, val revision: String) {
    fun resolve(entries: Map<Long, LedgerEntry>) = entries[id]?.takeIf { assistantChatEntryRevision(it) == revision }

    companion object {
        fun from(entry: LedgerEntry) = AssistantChatEntryRef(entry.id, assistantChatEntryRevision(entry))
    }
}

private fun assistantChatEntryRevision(entry: LedgerEntry): String {
    val fields = JSONArray(listOf(
        entry.id, entry.timestamp, entry.type.value, entry.amountCents, entry.title, entry.category,
        entry.incomeSource, entry.placeId, entry.placeName, entry.note, entry.routeOrigin,
        entry.routeDestination, entry.singleLevelCategory, entry.multiLevelCategory,
        JSONArray(entry.multiLevelCategories)
    ))
    return MessageDigest.getInstance("SHA-256").digest(fields.toString().toByteArray(Charsets.UTF_8))
        .joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }
}

internal data class AssistantChatEvidence(
    val label: String,
    val scope: String,
    val summary: String,
    val entries: List<AssistantChatEntryRef>,
    val matchedCount: Int,
    val order: AssistantQueryOrder
) {
    fun resolve(entriesById: Map<Long, LedgerEntry>): AssistantLedgerEvidence = AssistantLedgerEvidence(
        label, scope, summary,
        entries.mapNotNull { it.resolve(entriesById) },
        matchedCount, order
    )

    companion object {
        fun from(evidence: AssistantLedgerEvidence) = AssistantChatEvidence(
            evidence.label, evidence.scope, evidence.summary, evidence.entries.map(AssistantChatEntryRef::from),
            evidence.matchedCount, evidence.order
        )
    }
}

/** A late or superseded reply cannot create a deleted day or overwrite other turns. */
internal fun completeAssistantChatTurn(
    days: List<AssistantChatDay>,
    day: String,
    result: AssistantChatTurn
): List<AssistantChatDay> {
    val session = days.firstOrNull { it.day == day } ?: return days
    val index = session.turns.indexOfFirst { it.id == result.id && it.answer == null && it.error == null }
    if (index < 0) return days
    val updated = session.copy(turns = session.turns.toMutableList().also { it[index] = result })
    return days.map { if (it.day == day) updated else it }
}

private fun JSONArray.objects(): List<JSONObject> =
    (0 until length()).mapNotNull(::optJSONObject)

private fun JSONObject.text(key: String): String? =
    (opt(key) as? String)?.takeIf(String::isNotBlank)

private fun AssistantQueryScope.toSavedScope(): JSONObject {
    fun encodeFilters(filters: List<AssistantQueryFilter>) = JSONArray(filters.map {
        JSONObject().put("kind", it.kind.name).put("value", it.value).put("label", it.label)
    })
    return JSONObject().put("start", start?.toString() ?: JSONObject.NULL).put("end", end.toString())
        .put("flow", flow.name).put("include", encodeFilters(include)).put("exclude", encodeFilters(exclude))
        .put("matchAll", matchAll).put("weekdays", JSONArray(weekdays.map(DayOfWeek::name)))
        .put("order", order.name).put("limit", limit).put("periodLabel", periodLabel)
        .put("merchantDiningOnly", merchantDiningOnly)
}

private fun JSONObject.toReusableScope(): AssistantQueryScope? = runCatching {
    fun decodeFilters(key: String): List<AssistantQueryFilter> {
        val array = getJSONArray(key)
        require(array.length() <= MAX_ASSISTANT_LEDGER_FILTERS)
        return List(array.length()) { index ->
            val filter = array.getJSONObject(index)
            val kind = AssistantFilterKind.valueOf(filter.getString("kind"))
            val value = filter.getString("value")
            val label = filter.getString("label")
            require(value.isNotBlank() && label.isNotBlank())
            AssistantQueryFilter(kind, value, label)
        }
    }
    val start = if (isNull("start")) null else LocalDate.parse(getString("start"))
    val end = LocalDate.parse(getString("end"))
    val days = getJSONArray("weekdays")
    val limit = getInt("limit")
    require((start == null || start <= end) && days.length() <= 7 && limit in 1..50)
    AssistantQueryScope(
        start, end, AssistantQueryFlow.valueOf(getString("flow")), decodeFilters("include"), decodeFilters("exclude"),
        getBoolean("matchAll"), List(days.length()) { DayOfWeek.valueOf(days.getString(it)) }.toSet(),
        AssistantQueryOrder.valueOf(getString("order")), limit,
        periodLabel = text("periodLabel"), merchantDiningOnly = getBoolean("merchantDiningOnly")
    )
}.getOrNull()

internal fun encodeAssistantChatDay(day: AssistantChatDay): String = JSONObject()
    .put("version", 1)
    .put("turns", JSONArray(day.turns.map { turn ->
        JSONObject()
            .put("id", turn.id)
            .put("question", turn.question)
            .put("answer", turn.answer)
            .put("error", turn.error)
            .put("local", turn.local)
            .put("context", turn.contextKey)
            .put("conversationKey", turn.conversationKey)
            .apply {
                if (turn.actions.isNotEmpty()) put("actions", JSONArray(turn.actions.map { it.encode() }))
                if (turn.affected.isNotEmpty()) put("affected", JSONArray(turn.affected.map {
                    JSONObject().put("id", it.id).put("revision", it.revision)
                }))
            }
            .put("followUp", turn.followUp?.let {
                JSONObject().put("question", it.question).put("scope", it.scopeSummary).put("clarification", it.clarification)
                    .apply {
                        if (it.verifiedFacts.isNotBlank()) put("verifiedFacts", it.verifiedFacts)
                        if (it.continuesQuery) put("continuesQuery", true)
                        it.merchantName?.let { name -> put("merchant", name) }
                        it.reusableScope?.let { scope -> put("reusableScope", scope.toSavedScope()) }
                    }
            })
            .put("evidence", JSONArray(turn.evidence.map { scope ->
                JSONObject().put("label", scope.label).put("scope", scope.scope).put("summary", scope.summary)
                    .put("count", scope.matchedCount).put("order", scope.order.name)
                    .put("rows", JSONArray(scope.entries.map {
                        JSONObject().put("id", it.id).put("revision", it.revision)
                    }))
            }))
    })).toString()

internal fun decodeAssistantChatDay(day: String, raw: String): AssistantChatDay {
    val objectData = JSONObject(raw)
    require(objectData.getInt("version") == 1)
    return AssistantChatDay(day, objectData.getJSONArray("turns").objects().map { turn ->
        val answer = turn.text("answer")
        val error = turn.text("error") ?: ASSISTANT_INTERRUPTED_CHAT.takeIf { answer == null }
        AssistantChatTurn(
            id = turn.getString("id"),
            question = turn.getString("question"),
            answer = answer,
            error = error,
            local = turn.optBoolean("local"),
            contextKey = turn.optString("context"),
            conversationKey = turn.optString("conversationKey"),
            actions = turn.optJSONArray("actions")?.objects()?.mapNotNull(AssistantAppAction::decode).orEmpty(),
            affected = turn.optJSONArray("affected")?.objects()?.map {
                AssistantChatEntryRef(it.getLong("id"), it.getString("revision"))
            }.orEmpty(),
            followUp = turn.optJSONObject("followUp")?.let {
                AssistantQueryTurn(
                    it.getString("question"), it.optString("scope"), it.optString("clarification"),
                    it.optString("verifiedFacts").takeIf { facts -> facts.length <= 20_000 }.orEmpty(),
                    it.optBoolean("continuesQuery"),
                    merchantName = it.text("merchant"),
                    reusableScope = it.optJSONObject("reusableScope")?.toReusableScope(),
                )
            },
            evidence = turn.getJSONArray("evidence").objects().map { scope ->
                AssistantChatEvidence(
                    scope.getString("label"), scope.getString("scope"), scope.getString("summary"),
                    scope.getJSONArray("rows").objects().map { AssistantChatEntryRef(it.getLong("id"), it.getString("revision")) },
                    scope.getInt("count"), AssistantQueryOrder.valueOf(scope.getString("order"))
                )
            }
        )
    })
}

internal data class AssistantChatLoad(val days: List<AssistantChatDay>, val unreadableDays: Set<String>)

/** Each local-calendar day is an atomic file in Android's private no-backup directory. */
internal class AssistantChatHistoryStore(context: Context) {
    private val directory = File(context.noBackupFilesDir, "assistant_chat")
    private val filename = Regex("""([0-9]{4}-[0-9]{2}-[0-9]{2})\.json(?:\.(?:new|bak))?""")

    private fun file(day: String): AtomicFile {
        require(LocalDate.parse(day).toString() == day)
        return AtomicFile(File(directory, "$day.json"))
    }

    fun load(): AssistantChatLoad {
        if (!directory.exists()) return AssistantChatLoad(emptyList(), emptySet())
        val names = checkNotNull(directory.list()) { "Chat directory unreadable" }
        val dates = names.mapNotNull { filename.matchEntire(it)?.groupValues?.get(1) }.distinct().sortedDescending()
        val unreadable = mutableSetOf<String>()
        val days = dates.mapNotNull { day ->
            try {
                decodeAssistantChatDay(day, file(day).readFully().toString(Charsets.UTF_8))
            } catch (_: FileNotFoundException) {
                // A first write interrupted before the atomic rename can leave only its .new file.
                if (File(directory, "$day.json").exists() || File(directory, "$day.json.bak").exists()) unreadable += day
                null
            } catch (_: Exception) {
                unreadable += day
                null
            }
        }
        return AssistantChatLoad(days, unreadable)
    }

    fun save(day: AssistantChatDay) {
        val bytes = encodeAssistantChatDay(day).toByteArray(Charsets.UTF_8)
        val target = file(day.day)
        val output = target.startWrite()
        try {
            output.write(bytes)
            target.finishWrite(output)
        } catch (failure: Exception) {
            target.failWrite(output)
            throw failure
        }
    }

    fun delete(day: String) {
        val target = file(day)
        target.delete()
        if (directory.exists()) {
            val remaining = checkNotNull(directory.list())
            check(remaining.none { filename.matchEntire(it)?.groupValues?.get(1) == day })
        }
    }
}

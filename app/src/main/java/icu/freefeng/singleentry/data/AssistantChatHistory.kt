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

internal fun assistantChatDay(timestamp: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate().toString()

internal data class AssistantChatDay(val day: String, val turns: List<AssistantChatTurn>) {
    fun previousQuestion(contextKey: String, conversationKey: String? = null): AssistantQueryTurn? {
        val compatible = turns.asReversed().asSequence()
            .filter { turn -> turn.followUp != null &&
                (turn.contextKey == contextKey || (conversationKey != null && turn.conversationKey == conversationKey))
            }
        val latestChat = compatible.firstOrNull() ?: return null
        val date = LocalDate.parse(day)
        // An earlier version saved some missed date-only follow-ups as empty queries.
        val newest = compatible.dropWhile { turn ->
            val query = requireNotNull(turn.followUp)
            turn.local && query.reusableScope == null && query.merchantName == null &&
                query.scopeSummary.isBlank() && query.verifiedFacts.isBlank() &&
                assistantDateFollowUpPeriods(turn.question, date) != null
        }.firstOrNull() ?: latestChat
        val latest = requireNotNull(newest.followUp)
        val restoredFacts = if (newest.contextKey != contextKey) "" else if (latest.continuesQuery && latest.verifiedFacts.isBlank()) {
            compatible.filter { it.contextKey == contextKey }.mapNotNull { it.followUp }.firstOrNull {
                it.question == latest.question && it.scopeSummary == latest.scopeSummary && it.verifiedFacts.isNotBlank()
            }?.verifiedFacts.orEmpty()
        } else latest.verifiedFacts
        val recent = compatible.mapNotNull { turn ->
            turn.answer?.takeIf(String::isNotBlank)?.let { reply ->
                val contextReply = if (assistantLedgerNameIntent(turn.question) != null) {
                    "这一轮查过名称。具体名称需按当前范围重新查询。"
                } else reply.take(360)
                AssistantConversationPair(turn.question.take(240), contextReply)
            }
        }.take(4).toList().asReversed()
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
)

/** Existing ledger rows are linked by ID and revision, with no duplicate copy of their details. */
internal data class AssistantChatEntryRef(val id: Long, val revision: String) {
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
        entries.mapNotNull { ref -> entriesById[ref.id]?.takeIf { assistantChatEntryRevision(it) == ref.revision } },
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

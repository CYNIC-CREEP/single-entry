package icu.freefeng.singleentry

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import icu.freefeng.singleentry.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

internal class LedgerAssistantViewModel(application: Application) : AndroidViewModel(application) {
    private val settings = AssistantSettingsStore(application)
    private var permission by mutableStateOf(settings.operationPermission)
    val operationPermission get() = permission
    var pendingOperation by mutableStateOf<AssistantProposal?>(null)
    var clarification by mutableStateOf<AssistantIntentQuestion?>(null)
    private var lastSelection: Pair<String, List<LedgerEntry>>? = null

    /** The visible five-row viewport scrolls over all requested items. Hidden analyses are not displayed selections. */
    fun recentForOperation(turns: List<AssistantChatTurn>, entries: Map<Long, LedgerEntry>, displayedOnly: Boolean): List<LedgerEntry> {
        val turn = turns.lastOrNull() ?: return emptyList()
        // A pre-upgrade fast-food card can have a narrower verified selection on screen.
        val full = lastSelection?.takeIf { (id, rows) ->
            id == turn.id && (!turn.local || turn.evidence.singleOrNull()?.matchedCount == rows.size ||
                (turn.evidence.isEmpty() && chatDays.any { it.turns.lastOrNull() === turn }))
        }?.second
        if (full != null && (!displayedOnly || turn.affected.isNotEmpty())) {
            return full.takeIf { rows -> rows.all { entries[it.id] == it } }.orEmpty()
        }
        return turn.operationRows(entries, displayedOnly)
    }

    fun setOperationPermission(value: AssistantPermission) {
        settings.operationPermission = value
        permission = value
        if (value == AssistantPermission.READ_ONLY) {
            pendingOperation = null
            clarification = null
        }
    }
    private var library = AssistantModelLibrary()
    private val modelDrafts = mutableMapOf<AssistantProvider, AssistantConfig>()
    private var modelRequestRevision = 0
    private var modelLoadFailed = false
    private val history = AssistantChatHistoryStore(application)
    private val chatWrites = Channel<ChatWrite>(Channel.UNLIMITED)
    private val unreadableChatDays = mutableSetOf<String>()
    private val chatWriteErrors = mutableSetOf<String>()
    private val deletingChatDays = mutableSetOf<String>()
    private var chatLoadFailed = false
    private var questionJob: Job? = null
    private var configuration = AssistantConfig()
    private var cache: AssistantReportCache? = null
    private var attempt = AssistantAttempt()
    private var boundContext = ""
    private var boundQuestionContext = ""
    private var attemptedSession = 0L
    var reportStale by mutableStateOf(false)
        private set
    var initialized by mutableStateOf(false)
        private set
    var configRevision by mutableIntStateOf(0)
        private set
    var configured by mutableStateOf(false)
        private set
    var modelSettingsReady by mutableStateOf(false)
        private set
    var modelProfiles by mutableStateOf<List<AssistantModelProfile>>(emptyList())
        private set
    var selectedModelId by mutableStateOf<String?>(null)
        private set
    val selectedProfile: AssistantModelProfile? get() = modelProfiles.firstOrNull { it.id == selectedModelId }
    var profileRevision by mutableIntStateOf(0)
        private set
    var autoAnalysisEnabled by mutableStateOf(true)
        private set
    val busy: Boolean get() = reportBusy || questionBusy || settingsBusy
    var reportBusy by mutableStateOf(false)
        private set
    var settingsBusy by mutableStateOf(false)
        private set
    val questionBusy: Boolean get() = activeChatTurnId != null
    var report by mutableStateOf<AssistantReport?>(null)
        private set
    var reportAt by mutableLongStateOf(0L)
        private set
    var reportError by mutableStateOf("")
        private set
    var chatDays by mutableStateOf<List<AssistantChatDay>>(emptyList())
        private set
    var activeChatDay by mutableStateOf<String?>(null)
        private set
    var activeChatTurnId by mutableStateOf<String?>(null)
        private set
    var streamingReply by mutableStateOf("")
        private set
    var chatHistoryError by mutableStateOf("")
        private set
    var error by mutableStateOf("")
        private set
    var settingsMessage by mutableStateOf("")
        private set
    var models by mutableStateOf<List<AssistantCatalogModel>>(emptyList())
        private set
    var modelsRevision by mutableIntStateOf(0)
        private set

    init {
        viewModelScope.launch {
            val (loadedModels, storedCache, storedAttempt) = withContext(Dispatchers.IO) {
                Triple(runCatching { settings.loadModels() }, settings.loadCache(), settings.loadAttempt())
            }
            loadedModels.onSuccess { stored ->
                publishModels(stored.library)
                stored.legacyDraft?.let { modelDrafts[AssistantProvider.forEndpoint(it.endpoint)] = it }
            }.onFailure {
                modelLoadFailed = true
                error = "暂时无法读取本机模型配置"
            }
            cache = storedCache
            attempt = storedAttempt
            configured = configuration.isConfigured
            autoAnalysisEnabled = configuration.autoAnalysisEnabled
            report = cache?.report
            reportAt = cache?.createdAt ?: 0L
            configRevision++
            modelSettingsReady = true

            withContext(Dispatchers.IO) { runCatching { history.load() } }.onSuccess {
                chatDays = it.days
                unreadableChatDays += it.unreadableDays
            }.onFailure { chatLoadFailed = true }
            showChatStorageStatus()
            initialized = true
        }
        viewModelScope.launch {
            for (write in chatWrites) {
                val saved = withContext(Dispatchers.IO) {
                    runCatching {
                        if (write.content == null) history.delete(write.day) else history.save(write.content)
                    }.isSuccess
                }
                if (saved) chatWriteErrors.remove(write.day) else chatWriteErrors.add(write.day)
                write.restoreOnFailure?.let { deleted ->
                    deletingChatDays.remove(write.day)
                    if (!saved) chatDays = (chatDays + deleted).sortedByDescending { it.day }
                }
                showChatStorageStatus()
            }
        }
    }

    fun modelDraft(provider: AssistantProvider): AssistantConfig {
        return modelDrafts[provider]
            ?: library.models.firstOrNull { it.profile().provider == provider }?.config
            ?: AssistantConfig(provider.baseUrl, provider.modelIds.firstOrNull().orEmpty(), autoAnalysisEnabled = false)
    }

    fun updateModelDraft(provider: AssistantProvider, input: AssistantConfig) {
        if (!modelSettingsReady || modelLoadFailed) return
        val previous = modelDraft(provider)
        val draft = assistantSettingsDraft(input, previous)
        if (draft.matchesSettings(previous)) return
        modelDrafts[provider] = draft
        modelRequestRevision++
    }

    fun bindFacts(facts: LedgerAssistantFacts) {
        if (configured) {
            val key = assistantContextKey(configuration, facts.summary)
            if (boundContext != key) {
                boundContext = key
                reportStale = cache != null && cache?.contextKey != key
                reportError = if (!attempt.succeeded) "上次分析未完成，点击刷新后重试" else ""
            }
        }
        if (boundQuestionContext != facts.questionContextFingerprint) {
            boundQuestionContext = facts.questionContextFingerprint
            invalidateActiveQuestion()
        }
    }

    fun shouldAutomaticallyAnalyze(facts: LedgerAssistantFacts): Boolean {
        if (!initialized || !configured) return false
        return assistantShouldAutoAnalyze(AssistantAppSession.startedAt, cache, attempt,
            autoAnalysisEnabled, facts.transactionCount > 0, attemptedSession == AssistantAppSession.startedAt)
    }

    fun generateReport(facts: LedgerAssistantFacts, automatic: Boolean = false) {
        if (busy || !configured || facts.transactionCount == 0) return
        bindFacts(facts)
        if (automatic && !shouldAutomaticallyAnalyze(facts)) return
        attemptedSession = AssistantAppSession.startedAt
        val key = boundContext
        val config = configuration
        launchOperation(Operation.REPORT) {
            attempt = AssistantAttempt(key, System.currentTimeMillis(), succeeded = false)
            settings.saveAttempt(attempt)
            val result = parseAssistantReport(LedgerAssistantClient.complete(config, ASSISTANT_REPORT_REQUEST, facts.summary))
            val completed = AssistantReportCache(key, System.currentTimeMillis(), result)
            cache = completed
            attempt = AssistantAttempt(key, completed.createdAt, succeeded = true)
            settings.saveCache(completed)
            settings.saveAttempt(attempt)
            // Keep the last successful snapshot even if the ledger changed during the request.
            report = result
            reportAt = completed.createdAt
            reportStale = boundContext != key
        }
    }

    private fun publishModels(updated: AssistantModelLibrary) {
        library = updated
        modelProfiles = updated.models.map(AssistantStoredModel::profile)
        selectedModelId = updated.selectedId
        val active = updated.active ?: AssistantConfig(autoAnalysisEnabled = false)
        if (!active.matchesSettings(configuration)) {
            configuration = active
            configured = active.isConfigured
            autoAnalysisEnabled = active.autoAnalysisEnabled
            configRevision++
            invalidateActiveQuestion()
            cache = null
            attempt = AssistantAttempt()
            boundContext = ""
            report = null
            reportAt = 0L
            reportStale = false
            attemptedSession = 0L
            reportError = ""
        }
    }

    private suspend fun storeModels(updated: AssistantModelLibrary) {
        check(modelSettingsReady && !modelLoadFailed) { "暂时无法写入本机模型配置" }
        try {
            withContext(Dispatchers.IO) { settings.saveModels(updated) }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            throw ModelStorageException()
        }
        publishModels(updated)
    }

    fun selectModel(id: String?) = launchOperation(Operation.SETTINGS) {
        if (id != selectedModelId) storeModels(library.select(id))
    }

    fun deleteModel(id: String) = launchOperation(Operation.SETTINGS) {
        val removed = library.models.find { it.id == id } ?: return@launchOperation
        storeModels(library.remove(id))
        val provider = removed.profile().provider
        val draft = modelDrafts[provider]?.let(::assistantPersistableSettings)
        if (draft != null && draft.endpoint == removed.config.endpoint && draft.model == removed.config.model &&
            draft.apiKey == removed.config.apiKey) modelDrafts.remove(provider)
    }

    fun updateThinking(thinking: AssistantThinking) = launchOperation(Operation.SETTINGS) {
        val updated = library.thinking(thinking)
        if (updated !== library) storeModels(updated)
    }

    fun clearSettingsFeedback() { error = ""; settingsMessage = "" }

    fun clearModelList() {
        models = emptyList()
        modelRequestRevision++
        clearSettingsFeedback()
    }

    fun prepareActiveModelDiscovery() {
        val active = library.active ?: return
        clearModelList()
        // Use the selected profile, even when another saved service has the same provider type.
        modelDrafts[AssistantProvider.forEndpoint(active.endpoint)] = active
    }

    private fun validateModelDraft(config: AssistantConfig): AssistantConfig {
        val provider = AssistantProvider.forEndpoint(config.endpoint)
        return assistantPersistableSettings(assistantSettingsDraft(config, modelDraft(provider)))
    }

    fun discoverModels(config: AssistantConfig) = launchOperation(Operation.SETTINGS) {
        val revision = modelRequestRevision
        val connection = validateModelDraft(config)
        models = emptyList()
        val detected = LedgerAssistantClient.listModels(connection)
        if (revision != modelRequestRevision) return@launchOperation
        models = detected
        modelsRevision++
        settingsMessage = "已从服务端识别 ${models.size} 个模型，请选择支持对话的模型"
    }

    fun saveModel(config: AssistantConfig) = launchOperation(Operation.SETTINGS) {
        if (modelLoadFailed) throw ModelStorageException()
        val connection = validateModelDraft(config)
        val reportedName = models.firstOrNull { it.id == connection.model }?.name
        storeModels(library.save(connection, reportedName))
        val provider = AssistantProvider.forEndpoint(connection.endpoint)
        library.active?.let { modelDrafts[provider] = it }
        settingsMessage = "模型已保存"
        profileRevision++
    }

    /** The caller passes only the description that the user explicitly chose to send. */
    suspend fun suggestLedgerRelabel(description: String, choices: List<AssistantTagOption>): AssistantTagOption? {
        val config = configuration
        val text = description.trim().take(160)
        if (!config.isConfigured || text.isBlank() || choices.isEmpty()) return null
        val revision = configRevision
        val possibleTags = choices.joinToString("\n") { "${it.id} = ${it.displayName}" }
        val reply = LedgerAssistantClient.complete(
            config,
            "项目描述：$text",
            facts = possibleTags,
            mode = AssistantResponseMode.TAG
        )
        if (revision != configRevision) return null
        return assistantSuggestedTagFromReply(reply, choices)
    }

    /** Store the literal chat bubble separately from the query recovered for a retry. */
    fun recordLocalLedgerAction(question: String, response: String, affected: List<LedgerEntry> = emptyList(),
        list: AssistantBillList? = null, queryQuestion: String = question) {
        if (!initialized || chatLoadFailed) return
        val day = assistantChatDay(System.currentTimeMillis())
        if (day in unreadableChatDays || day in deletingChatDays) return
        val session = chatDays.firstOrNull { it.day == day } ?: AssistantChatDay(day, emptyList())
        val refs = affected.map(AssistantChatEntryRef::from)
        val results = list?.entries.orEmpty()
        val evidence = if (list == null || !list.showRows || results.isEmpty()) emptyList() else listOf(
            AssistantChatEvidence(list.label, "", assistantBillSummary(results), results.map(AssistantChatEntryRef::from),
                results.size, AssistantQueryOrder.RECENT))
        val query = list?.let { AssistantQueryTurn(question = queryQuestion.trim().take(800),
            scopeSummary = it.label, reusableScope = it.scope) }
        val turn = AssistantChatTurn(UUID.randomUUID().toString(), question.trim().take(800),
            answer = friendlyAssistantReply(response, question), affected = refs, evidence = evidence,
            local = query != null, followUp = query,
            contextKey = if (configuration.isConfigured) assistantContextKey(configuration, boundQuestionContext)
                else boundQuestionContext,
            conversationKey = if (configuration.isConfigured) assistantContextKey(configuration, "chat-v1") else "local")
        if (affected.isNotEmpty() || results.isNotEmpty()) lastSelection = turn.id to affected.ifEmpty { results }
        updateChatDay(session.copy(turns = session.turns + turn))
    }

    fun ask(
        facts: LedgerAssistantFacts,
        question: String,
        entries: List<LedgerEntry>,
        places: List<Place>,
        preferences: AppPreferences,
        recognize: (List<LedgerEntry>) -> List<LedgerEntry>,
        recent: List<LedgerEntry> = emptyList(),
        resume: AssistantResumedQuery? = null,
    ): Boolean {
        val text = (resume?.question ?: question).trim().take(800)
        if (busy || !initialized || text.isBlank()) return false
        val requestedAt = System.currentTimeMillis()
        val day = assistantChatDay(requestedAt)
        if (chatLoadFailed || day in unreadableChatDays || day in deletingChatDays) return false
        bindFacts(facts)
        val ledgerContext = boundQuestionContext
        val settingsRevision = configRevision
        val config = configuration
        val queryContext = if (config.isConfigured) assistantContextKey(config, ledgerContext) else ledgerContext
        val conversationKey = if (config.isConfigured) assistantContextKey(config, "chat-v1") else "local"
        val session = chatDays.firstOrNull { it.day == day } ?: AssistantChatDay(day, emptyList())
        val previous = if (resume == null) session.previousQuestion(queryContext, conversationKey)
            else resume.previous?.let { AssistantChatDay(day, listOf(it)).previousQuestion(queryContext, conversationKey) }
        val pending = AssistantChatTurn(
            UUID.randomUUID().toString(), question.trim().take(800), contextKey = queryContext, conversationKey = conversationKey
        )
        activeChatDay = day
        activeChatTurnId = pending.id
        streamingReply = ""
        updateChatDay(session.copy(turns = session.turns + pending))
        questionJob = viewModelScope.launch {
            var draft = pending
            val reply = StringBuilder()
            fun stillActive() = activeChatTurnId == pending.id
            fun stillCurrent() = stillActive() && ledgerContext == boundQuestionContext && settingsRevision == configRevision
            try {
                val result = runAssistantAgent(config, text, previous, entries, requestedAt,
                    stillCurrent = ::stillCurrent,
                    onEvidence = { evidence ->
                        if (stillCurrent()) {
                            val visible = wantsBillRows(text, verifiedLookup = true)
                            val matches = evidence.map { if (visible) it.rowsForChat(text) else it.allMatches }
                            lastSelection = pending.id to matches.flatten().distinctBy { it.id }
                            val display = if (!visible) emptyList() else evidence.zip(matches) { item, rows ->
                                AssistantChatEvidence.from(item.copy(entries = rows, matchedCount = rows.size))
                            }
                            draft = draft.copy(evidence = display)
                            saveChatTurn(day, draft)
                        }
                    },
                    onDelta = { delta ->
                        if (!stillCurrent()) throw AssistantLedgerChangedException()
                        reply.append(delta)
                        streamingReply = reply.toString()
                    },
                    places = places, preferences = preferences, recognize = recognize.takeIf { resume == null },
                    permission = if (resume != null) AssistantPermission.READ_ONLY else operationPermission,
                    recent = if (resume != null) emptyList() else recent)
                if (!stillCurrent()) throw AssistantLedgerChangedException()
                if (resume == null && operationPermission != AssistantPermission.READ_ONLY) {
                    pendingOperation = result.proposal
                    clarification = result.clarification
                }
                if (result.clarification != null || result.proposal != null) draft = draft.copy(evidence = emptyList())
                saveChatTurn(day, draft.copy(answer = result.text, followUp = result.turn,
                    actions = if (resume == null) result.actions else emptyList()))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                if (stillActive()) {
                    saveChatTurn(day, draft.copy(error = friendlyError(failure),
                        evidence = draft.evidence.takeIf { stillCurrent() }.orEmpty()))
                }
            } finally {
                if (stillActive()) {
                    activeChatDay = null
                    activeChatTurnId = null
                    streamingReply = ""
                }
            }
        }
        return true
    }

    private fun invalidateActiveQuestion() {
        val day = activeChatDay ?: return
        val id = activeChatTurnId ?: return
        val turn = chatDays.firstOrNull { it.day == day }?.turns?.firstOrNull { it.id == id }
        activeChatDay = null
        activeChatTurnId = null
        streamingReply = ""
        questionJob?.cancel()
        if (turn != null) {
            saveChatTurn(day, turn.copy(error = friendlyError(AssistantLedgerChangedException()), evidence = emptyList()))
        }
    }

    fun deleteChatDay(day: String) {
        if (!initialized) return
        val deleted = chatDays.firstOrNull { it.day == day } ?: return
        if (deleted.turns.any { it.id == lastSelection?.first }) lastSelection = null
        deletingChatDays.add(day)
        if (activeChatDay == day) {
            activeChatDay = null
            activeChatTurnId = null
            streamingReply = ""
            questionJob?.cancel()
        }
        chatDays = chatDays.filterNot { it.day == day }
        chatWrites.trySend(ChatWrite(day, null, restoreOnFailure = deleted.copy(turns = deleted.turns.map {
            if (it.answer == null && it.error == null) it.copy(error = ASSISTANT_INTERRUPTED_CHAT) else it
        })))
    }

    private fun updateChatDay(day: AssistantChatDay) {
        chatDays = (chatDays.filterNot { it.day == day.day } + day).sortedByDescending { it.day }
        chatWrites.trySend(ChatWrite(day.day, day))
    }

    private fun saveChatTurn(day: String, turn: AssistantChatTurn) {
        val updated = completeAssistantChatTurn(chatDays, day, turn)
        if (updated !== chatDays) updateChatDay(updated.first { it.day == day })
    }

    private fun showChatStorageStatus() {
        chatHistoryError = when {
            chatLoadFailed -> "暂时无法读取本机对话。"
            chatWriteErrors.isNotEmpty() -> "部分对话改动未保存到本机。"
            unreadableChatDays.isNotEmpty() -> "部分日期的对话暂时无法读取。"
            else -> ""
        }
    }

    private data class ChatWrite(
        val day: String,
        val content: AssistantChatDay?,
        val restoreOnFailure: AssistantChatDay? = null
    )
    private class ModelStorageException : Exception()
    private enum class Operation { REPORT, SETTINGS }

    private fun launchOperation(operation: Operation, block: suspend () -> Unit) {
        if (busy) return
        reportBusy = operation == Operation.REPORT
        settingsBusy = operation == Operation.SETTINGS
        val settingsRevision = modelRequestRevision
        when (operation) {
            Operation.REPORT -> reportError = ""
            Operation.SETTINGS -> { error = ""; settingsMessage = "" }
        }
        viewModelScope.launch {
            try { block() }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (failure: Exception) {
                val message = friendlyError(failure)
                when (operation) {
                    Operation.REPORT -> if (boundContext == attempt.contextKey) reportError = message
                    Operation.SETTINGS -> if (settingsRevision == modelRequestRevision) error = message
                }
            } finally { reportBusy = false; settingsBusy = false }
        }
    }

    private fun friendlyError(failure: Exception): String = when (failure) {
        is ModelStorageException -> "暂时无法写入本机模型配置"
        is AssistantLedgerChangedException -> "账本已更新，请根据最新记录重新提问"
        is AssistantToolRunException -> failure.message.orEmpty()
        is AssistantStreamException -> failure.message.orEmpty()
        is AssistantToolProtocolException -> if (failure.unsupported) {
            "当前模型接口不支持工具调用。请在右上角选择支持工具调用的模型。"
        } else "模型没有返回有效的工具调用或回复，可稍后重试。"
        is AssistantReportFormatException -> "模型回复未完整生成，请刷新或更换模型"
        is AssistantServiceException -> when (failure.statusCode) {
            401, 403 -> "接口认证失败，请检查 API Key 和模型权限"
            404, 405 -> "服务未提供该接口，可改选预置模型或手动填写"
            429 -> "接口限流或额度不足，请稍后手动重试"
            else -> "模型接口返回 HTTP ${failure.statusCode}，请检查配置"
        }
        is java.net.SocketTimeoutException -> "模型响应超时，可稍后手动重试"
        is IllegalArgumentException -> "请检查 HTTPS 地址、模型名称与 API Key；识别无结果时可使用预置或手填模型"
        else -> "无法完成请求，请检查网络与接口配置"
    }
}

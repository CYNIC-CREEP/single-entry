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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class LedgerAssistantViewModel(application: Application) : AndroidViewModel(application) {
    private val settings = AssistantSettingsStore(application)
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
    var autoAnalysisEnabled by mutableStateOf(true)
        private set
    var busy by mutableStateOf(false)
        private set
    var reportBusy by mutableStateOf(false)
        private set
    var report by mutableStateOf<AssistantReport?>(null)
        private set
    var reportAt by mutableLongStateOf(0L)
        private set
    var reportError by mutableStateOf("")
        private set
    var answer by mutableStateOf("")
        private set
    var questionError by mutableStateOf("")
        private set
    var error by mutableStateOf("")
        private set
    var settingsMessage by mutableStateOf("")
        private set
    var models by mutableStateOf<List<String>>(emptyList())
        private set
    var modelsRevision by mutableIntStateOf(0)
        private set

    init {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                configuration = settings.load()
                cache = settings.loadCache()
                attempt = settings.loadAttempt()
            }
            configured = configuration.isConfigured
            autoAnalysisEnabled = configuration.autoAnalysisEnabled
            report = cache?.report
            reportAt = cache?.createdAt ?: 0L
            initialized = true
            configRevision++
        }
    }

    suspend fun loadConfiguration(): AssistantConfig = withContext(Dispatchers.IO) { settings.load() }

    fun bindFacts(facts: LedgerAssistantFacts) {
        if (!configured) return
        val key = assistantContextKey(configuration, facts.summary)
        if (boundContext != key) {
            boundContext = key
            reportStale = cache != null && cache?.contextKey != key
            reportError = if (!attempt.succeeded) "上次分析未完成，点击刷新后重试" else ""
        }
        val questionKey = assistantContextKey(configuration, facts.questionSummary)
        if (boundQuestionContext != questionKey) {
            boundQuestionContext = questionKey
            answer = ""
            questionError = ""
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

    fun saveConfiguration(config: AssistantConfig) = launchOperation(Operation.SETTINGS) {
        val previousConnection = if (configuration.isConfigured) assistantContextKey(configuration, "") else ""
        withContext(Dispatchers.IO) {
            settings.save(config)
            configuration = settings.load()
        }
        configured = configuration.isConfigured
        autoAnalysisEnabled = configuration.autoAnalysisEnabled
        if (previousConnection != assistantContextKey(configuration, "")) {
            settings.clearReportCache()
            cache = null
            attempt = AssistantAttempt()
            boundContext = ""
            boundQuestionContext = ""
            report = null
            reportAt = 0L
            reportStale = false
            reportError = ""
            attemptedSession = 0L
            answer = ""
        }
        configRevision++
        settingsMessage = "已加密保存，${if (autoAnalysisEnabled) "自动分析已开启" else "自动分析已关闭"}"
    }

    fun clearConfiguration() {
        if (busy) return
        settings.clear()
        configuration = AssistantConfig()
        cache = null
        attempt = AssistantAttempt()
        boundContext = ""
        boundQuestionContext = ""
        configured = false
        report = null
        reportAt = 0L
        reportStale = false
        attemptedSession = 0L
        answer = ""
        models = emptyList()
        reportError = ""
        questionError = ""
        configRevision++
        settingsMessage = "已清除连接配置和分析缓存"
    }

    fun clearSettingsFeedback() { error = ""; settingsMessage = "" }

    fun clearModelList() { models = emptyList(); clearSettingsFeedback() }

    fun discoverModels(config: AssistantConfig) = launchOperation(Operation.SETTINGS) {
        models = emptyList()
        models = LedgerAssistantClient.listModels(config)
        modelsRevision++
        settingsMessage = "已从服务端识别 ${models.size} 个模型，请选择支持对话的模型"
    }

    fun testConnection(config: AssistantConfig) = launchOperation(Operation.SETTINGS) {
        LedgerAssistantClient.complete(config, "这是一次不包含账单数据的连接测试，请只回答：连接成功。")
        settingsMessage = "连接成功"
    }

    fun ask(facts: LedgerAssistantFacts, question: String) {
        if (busy) return
        bindFacts(facts)
        val context = boundQuestionContext
        launchOperation(Operation.QUESTION) {
            require(question.isNotBlank()) { "请输入问题" }
            answer = ""
            require(configuration.isConfigured) { "请先配置连接" }
            val result = LedgerAssistantClient.complete(configuration, question, facts.questionSummary,
                mode = AssistantResponseMode.QUESTION)
            if (boundQuestionContext == context) answer = result
            else questionError = "账本已更新，请根据最新汇总重新提问"
        }
    }

    private enum class Operation { REPORT, QUESTION, SETTINGS }

    private fun launchOperation(operation: Operation, block: suspend () -> Unit) {
        if (busy) return
        busy = true
        reportBusy = operation == Operation.REPORT
        when (operation) {
            Operation.REPORT -> reportError = ""
            Operation.QUESTION -> questionError = ""
            Operation.SETTINGS -> { error = ""; settingsMessage = "" }
        }
        viewModelScope.launch {
            try { block() }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (failure: Exception) {
                val message = friendlyError(failure)
                when (operation) {
                    Operation.REPORT -> if (boundContext == attempt.contextKey) reportError = message
                    Operation.QUESTION -> questionError = message
                    Operation.SETTINGS -> error = message
                }
            } finally { reportBusy = false; busy = false }
        }
    }

    private fun friendlyError(failure: Exception): String = when (failure) {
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

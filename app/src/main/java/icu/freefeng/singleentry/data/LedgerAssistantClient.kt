package icu.freefeng.singleentry.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

internal class AssistantServiceException(val statusCode: Int) : Exception("模型服务返回 HTTP $statusCode")

internal enum class AssistantResponseMode { REPORT, QUESTION }

internal fun interface AssistantTransport {
    fun execute(config: AssistantConfig, method: String, address: String, body: ByteArray?): Pair<Int, String>
}

private object DefaultAssistantTransport : AssistantTransport {
    override fun execute(config: AssistantConfig, method: String, address: String, body: ByteArray?): Pair<Int, String> {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = if (method == "GET") 20_000 else 60_000
            instanceFollowRedirects = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Authorization", "Bearer ${config.apiKey.trim()}")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setFixedLengthStreamingMode(body.size)
            }
        }
        return try {
            if (body != null) connection.outputStream.use { it.write(body) }
            val status = connection.responseCode
            val input = if (status in 200..299) connection.inputStream else connection.errorStream
            val text = input?.bufferedReader(Charsets.UTF_8)?.use { reader ->
                val result = StringBuilder()
                val buffer = CharArray(4096)
                while (true) {
                    val count = reader.read(buffer)
                    if (count < 0) break
                    require(result.length + count <= 1_000_000) { "模型响应过大" }
                    result.append(buffer, 0, count)
                }
                result.toString()
            }.orEmpty()
            status to text
        } finally { connection.disconnect() }
    }
}

internal object LedgerAssistantClient {
    private fun validateKey(config: AssistantConfig) {
        require(config.apiKey.isNotBlank() && config.apiKey.none(Char::isISOControl)) { "请填写有效 API Key" }
    }

    suspend fun listModels(
        config: AssistantConfig,
        transport: AssistantTransport = DefaultAssistantTransport
    ): List<String> = withContext(Dispatchers.IO) {
        validateKey(config)
        val response = transport.execute(config, "GET", assistantModelsEndpoint(config.endpoint), null)
        if (response.first !in 200..299) throw AssistantServiceException(response.first)
        val data = JSONObject(response.second).optJSONArray("data")
        val ids = buildList {
            if (data != null) for (i in 0 until minOf(data.length(), 500)) {
                val id = data.optJSONObject(i)?.optString("id").orEmpty().trim()
                if (id.isNotBlank() && id.length <= 120 && id.none(Char::isISOControl)) add(id)
            }
        }.distinct().sorted()
        require(ids.isNotEmpty()) { "服务未返回可选择的模型" }
        ids
    }

    suspend fun complete(
        config: AssistantConfig,
        question: String,
        facts: String? = null,
        transport: AssistantTransport = DefaultAssistantTransport,
        mode: AssistantResponseMode = AssistantResponseMode.REPORT
    ): String = withContext(Dispatchers.IO) {
        require(config.isConfigured) { "请先配置模型连接" }
        validateKey(config)
        val address = assistantCompletionEndpoint(config.endpoint)
        val identity = if (mode == AssistantResponseMode.QUESTION) LEDGER_ASSISTANT_QUESTION_IDENTITY else LEDGER_ASSISTANT_IDENTITY
        val messages = JSONArray().put(JSONObject().put("role", "system").put("content", identity))
            .put(JSONObject().put("role", "user").put("content", buildString {
                appendLine(question.trim().take(800))
                if (facts != null) { appendLine("下面是应用计算的账本统计："); append(facts) }
            }))
        fun request(completionLimit: Boolean): Pair<Int, String> {
            val payload = JSONObject().put("model", config.model.trim()).put("messages", messages).put("stream", false)
                .put(if (completionLimit) "max_completion_tokens" else "max_tokens", 1_600)
            if (AssistantProvider.forEndpoint(config.endpoint) != AssistantProvider.CUSTOM) {
                payload.put("thinking", JSONObject().put("type", "disabled"))
            }
            return transport.execute(config, "POST", address, payload.toString().toByteArray(Charsets.UTF_8))
        }
        var response = request(completionLimit = false)
        if (response.first == 400 && response.second.contains("max_tokens") && response.second.contains("max_completion_tokens")) {
            response = request(completionLimit = true)
        }
        if (response.first !in 200..299) throw AssistantServiceException(response.first)
        val choice = JSONObject(response.second).optJSONArray("choices")?.optJSONObject(0)
        val text = (choice?.optJSONObject("message")?.opt("content") as? String).orEmpty().trim()
        require(text.isNotBlank()) { "模型未返回文本" }
        if (choice?.optString("finish_reason") == "length") "$text\n\n（回复达到输出上限，可缩小问题后重试。）" else text
    }
}

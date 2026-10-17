package icu.freefeng.singleentry.data

internal enum class AssistantProvider(val label: String, val baseUrl: String, val modelIds: List<String>) {
    DEEPSEEK("DeepSeek", "https://api.deepseek.com", listOf("deepseek-flash", "deepseek-v4-pro")),
    MIMO("小米 MiMo", "https://api.xiaomimimo.com/v1", listOf("mimo-v2.5", "mimo-v2.5-pro")),
    CUSTOM("自定义 / 中转站", "", emptyList());

    companion object {
        fun forEndpoint(endpoint: String): AssistantProvider = entries.firstOrNull {
            it != CUSTOM && runCatching { assistantCompletionEndpoint(it.baseUrl) == assistantCompletionEndpoint(endpoint) }.getOrDefault(false)
        } ?: CUSTOM
    }
}

internal fun assistantModelsEndpoint(input: String): String =
    assistantCompletionEndpoint(input).removeSuffix("/chat/completions") + "/models"

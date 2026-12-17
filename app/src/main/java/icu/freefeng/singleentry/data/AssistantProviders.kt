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

/** The request ID stays the same when a provider updates the model behind it. */
internal data class AssistantCatalogModel(val id: String, val name: String? = null) {
    fun displayName(provider: AssistantProvider): String {
        val reported = name?.takeUnless { it.equals(id, ignoreCase = true) }
        if (provider != AssistantProvider.DEEPSEEK) return reported ?: id
        // Official versions as of 2026-12-14. https://api-docs.deepseek.com/zh-cn/quick_start/pricing/
        val version = when (id) {
            "deepseek-flash", "deepseek-v4-flash", "deepseek-v4-flash-vision-exp" -> "DeepSeek-V4.1-Flash-1214"
            "deepseek-v4-pro" -> "DeepSeek-V4-Pro-0813"
            else -> return reported ?: id
        }
        // /models may give only the family, or a newer revision.
        return if (reported == null || version.startsWith("$reported-", ignoreCase = true)) version else reported
    }
}

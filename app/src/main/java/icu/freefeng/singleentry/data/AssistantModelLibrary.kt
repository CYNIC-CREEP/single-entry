package icu.freefeng.singleentry.data

import org.json.JSONObject
import java.util.UUID

internal enum class AssistantThinking(val label: String) {
    DEFAULT("模型默认"), OFF("关闭"), LOW("低"), HIGH("高"), MAX("最高"), ON("开启")
}

internal fun AssistantConfig.thinkingOptions(): List<AssistantThinking> = when {
    AssistantProvider.forEndpoint(endpoint) == AssistantProvider.DEEPSEEK &&
        model.trim() in AssistantProvider.DEEPSEEK.modelIds ->
        listOf(AssistantThinking.DEFAULT, AssistantThinking.OFF, AssistantThinking.LOW, AssistantThinking.HIGH, AssistantThinking.MAX)
    AssistantProvider.forEndpoint(endpoint) == AssistantProvider.MIMO &&
        model.trim() in AssistantProvider.MIMO.modelIds ->
        listOf(AssistantThinking.DEFAULT, AssistantThinking.OFF, AssistantThinking.ON)
    else -> listOf(AssistantThinking.DEFAULT)
}

internal fun AssistantConfig.withThinking(value: AssistantThinking): AssistantConfig =
    AssistantConfig(endpoint, model, apiKey, autoAnalysisEnabled, value)

internal fun AssistantConfig.putThinking(payload: JSONObject, mode: AssistantResponseMode) {
    val options = thinkingOptions()
    val supported = when (mode) {
        AssistantResponseMode.PLAN, AssistantResponseMode.TAG, AssistantResponseMode.PDF_ANALYSIS -> AssistantThinking.OFF
        else -> thinking
    }
    if (supported !in options || supported == AssistantThinking.DEFAULT) return
    val enabled = supported != AssistantThinking.OFF
    payload.put("thinking", JSONObject().put("type", if (enabled) "enabled" else "disabled"))
    when (supported) {
        AssistantThinking.LOW -> payload.put("reasoning_effort", "low")
        AssistantThinking.HIGH -> payload.put("reasoning_effort", "high")
        AssistantThinking.MAX -> payload.put("reasoning_effort", "max")
        else -> Unit
    }
}

internal fun AssistantConfig.completionTokenLimit(mode: AssistantResponseMode): Int = when {
    mode == AssistantResponseMode.PLAN -> 2_200
    mode == AssistantResponseMode.TAG -> 128
    // Some compatible services count hidden reasoning against the completion limit.
    mode == AssistantResponseMode.PDF_ANALYSIS -> if (thinkingOptions().size == 1) 3_200 else 1_200
    thinking == AssistantThinking.OFF || thinkingOptions().size == 1 -> 1_600
    thinking == AssistantThinking.MAX -> 16_384
    else -> 8_192
}

/** Safe metadata suitable for rendering in a model picker. */
internal data class AssistantModelProfile(
    val id: String,
    val model: String,
    val endpoint: String,
    val provider: AssistantProvider,
    val thinking: AssistantThinking,
    val thinkingOptions: List<AssistantThinking>,
    val displayName: String
)

internal class AssistantStoredModel(val id: String, val config: AssistantConfig, val reportedName: String? = null) {
    fun profile(): AssistantModelProfile {
        val provider = AssistantProvider.forEndpoint(config.endpoint)
        return AssistantModelProfile(id, config.model, config.endpoint, provider, config.thinking, config.thinkingOptions(),
            AssistantCatalogModel(config.model, reportedName).displayName(provider))
    }
}

internal class AssistantModelLibrary(
    val models: List<AssistantStoredModel> = emptyList(),
    val selectedId: String? = null
) {
    val active: AssistantConfig? get() = models.find { it.id == selectedId }?.config

    fun select(id: String?): AssistantModelLibrary {
        if (id != null && models.none { it.id == id }) return this
        return AssistantModelLibrary(models, id)
    }

    fun remove(id: String): AssistantModelLibrary =
        AssistantModelLibrary(models.filterNot { it.id == id }, selectedId.takeUnless { it == id })

    fun save(
        input: AssistantConfig,
        reportedName: String? = null,
        newId: () -> String = { UUID.randomUUID().toString() }
    ): AssistantModelLibrary {
        val config = assistantPersistableSettings(input)
        require(config.isConfigured)
        val existing = models.find { it.config.endpoint == config.endpoint && it.config.model == config.model }
        val updated = AssistantStoredModel(
            existing?.id ?: newId(),
            if (existing == null) config else config.withThinking(existing.config.thinking),
            reportedName ?: existing?.reportedName
        )
        return AssistantModelLibrary(listOf(updated) + models.filterNot { it.id == updated.id }, updated.id)
    }

    fun thinking(value: AssistantThinking): AssistantModelLibrary {
        val active = active ?: return this
        if (value !in active.thinkingOptions() || value == active.thinking) return this
        return AssistantModelLibrary(models.map { model ->
            if (model.id == selectedId) AssistantStoredModel(model.id, model.config.withThinking(value), model.reportedName) else model
        }, selectedId)
    }
}

package icu.freefeng.singleentry.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.security.KeyStore
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

// Deliberately not a data class: generated toString/copy output must never print a key.
internal class AssistantConfig(
    val endpoint: String = "", val model: String = "", val apiKey: String = "",
    val autoAnalysisEnabled: Boolean = true,
    val thinking: AssistantThinking = AssistantThinking.DEFAULT
) {
    val isConfigured: Boolean get() = endpoint.isNotBlank() && model.isNotBlank() && apiKey.isNotBlank()
}

internal fun assistantCompletionEndpoint(input: String): String {
    val value = input.trim().trimEnd('/')
    val uri = runCatching { URI(value) }.getOrElse { throw IllegalArgumentException("请填写有效的 HTTPS 接口地址") }
    require(uri.scheme.equals("https", true) && !uri.host.isNullOrBlank()) { "接口地址必须使用 HTTPS" }
    require(uri.rawUserInfo == null && uri.rawQuery == null && uri.rawFragment == null) { "地址中不能包含密码、查询参数或片段" }
    val host = uri.host.lowercase(Locale.ROOT)
    val port = if (uri.port == -1 || uri.port == 443) "" else ":${uri.port}"
    val path = uri.normalize().rawPath.orEmpty().trimEnd('/')
    val suffix = if (path.endsWith("/chat/completions")) "" else "/chat/completions"
    return "https://$host$port$path$suffix"
}

internal fun assistantSettingsDraft(input: AssistantConfig, previous: AssistantConfig): AssistantConfig {
    val oldEndpoint = runCatching { assistantCompletionEndpoint(previous.endpoint) }.getOrNull()
    val newEndpoint = runCatching { assistantCompletionEndpoint(input.endpoint) }.getOrNull()
    val carriedKey = input.apiKey.trim().isNotEmpty() && input.apiKey.trim() == previous.apiKey.trim()
    val apiKey = if (oldEndpoint != null && oldEndpoint != newEndpoint && carriedKey) "" else input.apiKey
    return AssistantConfig(input.endpoint, input.model, apiKey, input.autoAnalysisEnabled, input.thinking)
}

internal fun assistantPersistableSettings(draft: AssistantConfig): AssistantConfig {
    val endpoint = runCatching { assistantCompletionEndpoint(draft.endpoint) }.getOrDefault("")
    val model = draft.model.trim().takeIf { it.length <= 120 && it.none(Char::isISOControl) }.orEmpty()
    val key = draft.apiKey.trim().takeIf {
        endpoint.isNotEmpty() && it.length <= 4096 && draft.apiKey.none(Char::isISOControl)
    }.orEmpty()
    val safeThinking = draft.thinking.takeIf { it in draft.thinkingOptions() } ?: AssistantThinking.DEFAULT
    return AssistantConfig(endpoint, model, key, draft.autoAnalysisEnabled, safeThinking)
}

internal fun AssistantConfig.matchesSettings(other: AssistantConfig): Boolean =
    endpoint == other.endpoint && model == other.model && apiKey == other.apiKey &&
        autoAnalysisEnabled == other.autoAnalysisEnabled && thinking == other.thinking

internal class LoadedAssistantModels(val library: AssistantModelLibrary, val legacyDraft: AssistantConfig?)

/** Separate from normal preferences and excluded from Android and JSON backups. */
internal class AssistantSettingsStore(context: Context) {
    private val preferences = context.getSharedPreferences("assistant_settings", Context.MODE_PRIVATE)

    var operationPermission: AssistantPermission
        get() {
            val saved = preferences.getString("ledger_permission", null)
            return AssistantPermission.entries.find { it.name == saved } ?: AssistantPermission.CONFIRM
        }
        set(value) = preferences.edit { putString("ledger_permission", value.name) }

    private fun loadLegacy(): AssistantConfig {
        val key = runCatching {
            val encrypted = preferences.getString("key_cipher", null) ?: return@runCatching ""
            val iv = preferences.getString("key_iv", null) ?: return@runCatching ""
            decrypt(encrypted, iv, null)
        }.getOrDefault("")
        return AssistantConfig(preferences.getString("endpoint", "").orEmpty(), preferences.getString("model", "").orEmpty(), key,
            preferences.getBoolean("auto_analysis", true))
    }

    fun loadModels(): LoadedAssistantModels {
        val serialized = preferences.getString("model_library_v1", null)
        if (serialized != null) {
            val objectValue = JSONObject(serialized)
            val encoded = objectValue.getJSONArray("models")
            val models = List(encoded.length()) { index ->
                val item = encoded.getJSONObject(index)
                val id = item.getString("id")
                val endpoint = item.getString("endpoint")
                val model = item.getString("model")
                val thinking = AssistantThinking.entries.find { it.name == item.optString("thinking") } ?: AssistantThinking.DEFAULT
                val key = decrypt(item.getString("cipher"), item.getString("iv"), binding(id, endpoint, model))
                val config = assistantPersistableSettings(AssistantConfig(endpoint, model, key, false, thinking))
                require(config.isConfigured)
                AssistantStoredModel(id, config, item.opt("reportedName") as? String)
            }
            val selection = objectValue.optString("selected").takeIf { id -> models.any { it.id == id } }
            return LoadedAssistantModels(AssistantModelLibrary(models, selection), null)
        }
        val legacy = assistantPersistableSettings(loadLegacy())
        if (!legacy.isConfigured) return LoadedAssistantModels(AssistantModelLibrary(), legacy.takeIf {
            it.endpoint.isNotBlank()
        })
        val migrated = AssistantModelLibrary().save(legacy)
        // Leave legacy fields intact when migration cannot be committed.
        // The view model will report the error rather than overwrite them.
        saveModels(migrated)
        return LoadedAssistantModels(migrated, null)
    }

    fun saveModels(library: AssistantModelLibrary) {
        val encoded = JSONArray()
        for (entry in library.models) {
            val id = entry.id
            val config = entry.config
            val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(Cipher.ENCRYPT_MODE, secretKey())
                updateAAD(binding(id, config.endpoint, config.model))
            }
            val encrypted = cipher.doFinal(config.apiKey.toByteArray(Charsets.UTF_8))
            encoded.put(JSONObject().put("id", id).put("endpoint", config.endpoint).put("model", config.model)
                .put("reportedName", entry.reportedName)
                .put("thinking", config.thinking.name)
                .put("iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
                .put("cipher", Base64.encodeToString(encrypted, Base64.NO_WRAP)))
        }
        val value = JSONObject().put("models", encoded).put("selected", library.selectedId ?: JSONObject.NULL)
        val editor = preferences.edit().putString("model_library_v1", value.toString())
            .remove("key_cipher").remove("key_iv").remove("endpoint").remove("model").remove("auto_analysis")
        check(editor.commit()) { "模型配置暂时无法写入本机" }
    }

    private fun decrypt(encrypted: String, iv: String, associated: ByteArray?): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)))
            associated?.let { updateAAD(it) }
        }
        return String(cipher.doFinal(Base64.decode(encrypted, Base64.NO_WRAP)), Charsets.UTF_8)
    }

    private fun binding(id: String, endpoint: String, model: String): ByteArray =
        "$id\n$endpoint\n$model".toByteArray(Charsets.UTF_8)

    fun loadCache(): AssistantReportCache? = runCatching {
        val key = preferences.getString("report_context", null) ?: return@runCatching null
        val report = preferences.getString("report_body", null) ?: return@runCatching null
        AssistantReportCache(key, preferences.getLong("report_at", 0L), parseAssistantReport(report))
    }.getOrNull()

    fun saveCache(cache: AssistantReportCache) = preferences.edit {
        putString("report_context", cache.contextKey)
        putLong("report_at", cache.createdAt)
        putString("report_body", cache.report.toJson())
    }

    fun loadAttempt() = AssistantAttempt(
        preferences.getString("attempt_context", "").orEmpty(),
        preferences.getLong("attempt_at", 0L), preferences.getBoolean("attempt_ok", true)
    )

    fun saveAttempt(attempt: AssistantAttempt) = preferences.edit {
        putString("attempt_context", attempt.contextKey)
        putLong("attempt_at", attempt.at)
        putBoolean("attempt_ok", attempt.succeeded)
    }

    fun clearReportCache() = preferences.edit {
        listOf("report_context", "report_at", "report_body", "attempt_context", "attempt_at", "attempt_ok").forEach { remove(it) }
    }

    fun clear() { preferences.edit { clear() } }

    private fun secretKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey("single_entry_assistant_key", null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder("single_entry_assistant_key", KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).build())
        }.generateKey()
    }
}

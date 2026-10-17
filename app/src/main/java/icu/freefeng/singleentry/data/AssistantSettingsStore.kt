package icu.freefeng.singleentry.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import java.net.URI
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

// Deliberately not a data class: generated toString/copy output must never print a key.
internal class AssistantConfig(
    val endpoint: String = "", val model: String = "", val apiKey: String = "",
    val autoAnalysisEnabled: Boolean = true
) {
    val isConfigured: Boolean get() = endpoint.isNotBlank() && model.isNotBlank() && apiKey.isNotBlank()
}

internal fun assistantCompletionEndpoint(input: String): String {
    val value = input.trim().trimEnd('/')
    val uri = runCatching { URI(value) }.getOrElse { throw IllegalArgumentException("请填写有效的 HTTPS 接口地址") }
    require(uri.scheme.equals("https", true) && !uri.host.isNullOrBlank()) { "接口地址必须使用 HTTPS" }
    require(uri.rawUserInfo == null && uri.rawQuery == null && uri.rawFragment == null) { "地址中不能包含密码、查询参数或片段" }
    return if (uri.path.endsWith("/chat/completions")) value else "$value/chat/completions"
}

/** Separate from normal preferences and excluded from Android and JSON backups. */
internal class AssistantSettingsStore(context: Context) {
    private val preferences = context.getSharedPreferences("assistant_settings", Context.MODE_PRIVATE)

    fun load(): AssistantConfig {
        val key = runCatching {
            val encrypted = preferences.getString("key_cipher", null) ?: return@runCatching ""
            val iv = preferences.getString("key_iv", null) ?: return@runCatching ""
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)))
            String(cipher.doFinal(Base64.decode(encrypted, Base64.NO_WRAP)), Charsets.UTF_8)
        }.getOrDefault("")
        return AssistantConfig(preferences.getString("endpoint", "").orEmpty(), preferences.getString("model", "").orEmpty(), key,
            preferences.getBoolean("auto_analysis", true))
    }

    fun save(config: AssistantConfig) {
        val endpoint = assistantCompletionEndpoint(config.endpoint)
        require(config.model.isNotBlank() && config.model.length <= 120) { "请填写模型名称" }
        require(config.apiKey.isNotBlank() && !config.apiKey.contains('\n') && !config.apiKey.contains('\r')) { "请填写有效的 API Key" }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val encrypted = cipher.doFinal(config.apiKey.trim().toByteArray(Charsets.UTF_8))
        preferences.edit {
            putString("endpoint", endpoint)
            putString("model", config.model.trim())
            putString("key_iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            putString("key_cipher", Base64.encodeToString(encrypted, Base64.NO_WRAP))
            putBoolean("auto_analysis", config.autoAnalysisEnabled)
        }
    }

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

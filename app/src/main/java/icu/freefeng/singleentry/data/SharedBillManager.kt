package icu.freefeng.singleentry.data

import android.content.Context
import android.os.Build
import icu.freefeng.singleentry.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.Locale
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object SharedBillManager {
    private const val BASE_URL = "https://pan.freefeng.icu"
    private const val SHARE_DIR = "/lanzou/Myapp/single entry/cloud/shares"
    private const val LOG_DIR = "/lanzou/Myapp/single entry/cloud/logs"
    private const val ITERATIONS = 210_000
    private const val RECORD_PREFS = "shared_bill_records"
    private const val RECORDS_KEY = "records"
    internal const val DAY_MILLIS = 24L * 60L * 60L * 1000L
    const val DEFAULT_SHARE_DAYS = 7
    private val random = SecureRandom()

    suspend fun upload(
        name: String,
        password: String,
        entries: List<LedgerEntry>,
        rangeStart: Long,
        rangeEnd: Long,
        expiresAt: Long,
        overwrite: Boolean = false
    ): Result<SharedBillRecord> = withContext(Dispatchers.IO) {
        val normalizedName = validate(name, password)
        val id = shareIdForCredentials(normalizedName, password)
        runCatching {
            if (entries.isEmpty()) error("选择的日期范围内没有账目")
            if (expiresAt <= System.currentTimeMillis()) error("共享失效时间必须晚于现在")
            // Authenticate the existing encrypted share before overwriting it.
            // Without this check a mistyped password hashes to another file
            // name and would silently create an unrelated share.
            val existing = if (overwrite) readPayload(normalizedName, password, checkExpiry = false) else null
            val createdAt = existing?.optLong("createdAt")?.takeIf { it > 0 }
                ?: System.currentTimeMillis()
            val plaintext = JSONObject().apply {
                put("formatVersion", 2)
                put("name", normalizedName)
                put("createdAt", createdAt)
                put("expiresAt", expiresAt)
                put("rangeStart", rangeStart)
                put("rangeEnd", rangeEnd)
                put("entries", JSONArray().apply { entries.forEach { put(entryJson(it)) } })
            }.toString().toByteArray(Charsets.UTF_8)
            val envelope = encryptForStorage(plaintext, password)
            uploadBytes("$SHARE_DIR/$id.seb", envelope, overwrite = overwrite)
            SharedBillRecord(id, normalizedName, rangeStart, rangeEnd, createdAt, expiresAt, entries.size)
        }.also { result ->
            logAttempt("upload", id, result.isSuccess, result.exceptionOrNull())
        }
    }

    suspend fun extend(name: String, password: String, expiresAt: Long): Result<SharedBillRecord> = withContext(Dispatchers.IO) {
        val normalizedName = runCatching { validate(name, password) }.getOrElse { return@withContext Result.failure(it) }
        val id = shareIdForCredentials(normalizedName, password)
        runCatching {
            if (expiresAt <= System.currentTimeMillis()) error("新的失效时间必须晚于现在")
            val root = readPayload(normalizedName, password, checkExpiry = false)
            root.put("formatVersion", 2)
            root.put("expiresAt", expiresAt)
            val entries = root.getJSONArray("entries")
            val envelope = encryptForStorage(root.toString().toByteArray(Charsets.UTF_8), password)
            uploadBytes("$SHARE_DIR/$id.seb", envelope, overwrite = true)
            recordFromPayload(id, root, entries.length())
        }.also { result -> logAttempt("extend", id, result.isSuccess, result.exceptionOrNull()) }
    }

    suspend fun delete(name: String, password: String): Result<Unit> = withContext(Dispatchers.IO) {
        val normalizedName = runCatching { validate(name, password) }.getOrElse { return@withContext Result.failure(it) }
        val id = shareIdForCredentials(normalizedName, password)
        runCatching {
            readPayload(normalizedName, password, checkExpiry = false)
            removeFile("$id.seb")
        }.also { result -> logAttempt("delete", id, result.isSuccess, result.exceptionOrNull()) }
    }

    suspend fun receive(name: String, password: String): Result<List<LedgerEntry>> = withContext(Dispatchers.IO) {
        val normalizedName = runCatching { validate(name, password) }.getOrElse { return@withContext Result.failure(it) }
        val id = shareIdForCredentials(normalizedName, password)
        runCatching {
            val root = readPayload(normalizedName, password, checkExpiry = true)
            val array = root.getJSONArray("entries")
            buildList {
                for (index in 0 until array.length()) add(entryFromJson(array.getJSONObject(index)))
            }.also { if (it.isEmpty()) error("共享账单中没有记录") }
        }.recoverCatching { error(it.message ?: "账单名称或密码不正确，或共享账单已经失效") }
            .also { result -> logAttempt("receive", id, result.isSuccess, result.exceptionOrNull()) }
    }

    fun loadRecords(context: Context): List<SharedBillRecord> = runCatching {
        val raw = context.getSharedPreferences(RECORD_PREFS, Context.MODE_PRIVATE).getString(RECORDS_KEY, null)
            ?: return emptyList()
        val array = JSONArray(raw)
        buildList {
            for (index in 0 until array.length()) {
                val json = array.getJSONObject(index)
                add(
                    SharedBillRecord(
                        id = json.getString("id"),
                        name = json.getString("name"),
                        rangeStart = json.optLong("rangeStart"),
                        rangeEnd = json.optLong("rangeEnd"),
                        createdAt = json.optLong("createdAt"),
                        expiresAt = json.optLong("expiresAt"),
                        entryCount = json.optInt("entryCount")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun saveRecord(context: Context, record: SharedBillRecord) {
        saveRecords(context, loadRecords(context).filterNot { it.id == record.id } + record)
    }

    fun removeRecord(context: Context, id: String) {
        saveRecords(context, loadRecords(context).filterNot { it.id == id })
    }

    private fun saveRecords(context: Context, records: List<SharedBillRecord>) {
        val json = JSONArray().apply {
            records.sortedByDescending(SharedBillRecord::createdAt).forEach { record ->
                put(JSONObject().apply {
                    put("id", record.id)
                    put("name", record.name)
                    put("rangeStart", record.rangeStart)
                    put("rangeEnd", record.rangeEnd)
                    put("createdAt", record.createdAt)
                    put("expiresAt", record.expiresAt)
                    put("entryCount", record.entryCount)
                })
            }
        }
        context.getSharedPreferences(RECORD_PREFS, Context.MODE_PRIVATE)
            .edit().putString(RECORDS_KEY, json.toString()).apply()
    }

    private fun readPayload(normalizedName: String, password: String, checkExpiry: Boolean): JSONObject {
        val id = shareIdForCredentials(normalizedName, password)
        val rawUrl = resolveRawUrl("$SHARE_DIR/$id.seb")
        val envelope = download(rawUrl)
        val root = JSONObject(String(decryptFromStorage(envelope, password), Charsets.UTF_8))
        val version = root.optInt("formatVersion")
        if (version !in 1..2 || root.optString("name") != normalizedName) error("账单名称或密码不正确")
        if (checkExpiry && version >= 2) {
            val expiry = root.optLong("expiresAt")
            if (expiry > 0 && expiry <= System.currentTimeMillis()) error("共享账单已经失效")
        }
        return root
    }

    private fun recordFromPayload(id: String, root: JSONObject, entryCount: Int) = SharedBillRecord(
        id = id,
        name = root.getString("name"),
        rangeStart = root.optLong("rangeStart"),
        rangeEnd = root.optLong("rangeEnd"),
        createdAt = root.optLong("createdAt", System.currentTimeMillis()),
        expiresAt = root.optLong("expiresAt"),
        entryCount = entryCount
    )

    private fun validate(name: String, password: String): String {
        val cleanName = name.trim().replace(Regex("\\s+"), " ")
        require(cleanName.length in 2..40) { "账单名称需要 2–40 个字符" }
        require(password.length in 6..64) { "密码至少需要 6 个字符" }
        return cleanName
    }

    internal fun shareIdForCredentials(name: String, password: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest("${name.lowercase(Locale.ROOT)}\u0000$password".toByteArray())
        return Base64.getUrlEncoder().withoutPadding().encodeToString(digest)
    }

    internal fun encryptForStorage(plain: ByteArray, password: String): ByteArray {
        val salt = ByteArray(16).also(random::nextBytes)
        val iv = ByteArray(12).also(random::nextBytes)
        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(plain)
        return ByteBuffer.allocate(4 + 4 + 1 + salt.size + 1 + iv.size + encrypted.size).apply {
            put(byteArrayOf('S'.code.toByte(), 'E'.code.toByte(), 'B'.code.toByte(), 1))
            putInt(ITERATIONS)
            put(salt.size.toByte())
            put(salt)
            put(iv.size.toByte())
            put(iv)
            put(encrypted)
        }.array()
    }

    internal fun decryptFromStorage(envelope: ByteArray, password: String): ByteArray {
        if (envelope.size < 40) error("共享格式不受支持")
        val buffer = ByteBuffer.wrap(envelope)
        val magic = ByteArray(4).also(buffer::get)
        if (!magic.contentEquals(byteArrayOf('S'.code.toByte(), 'E'.code.toByte(), 'B'.code.toByte(), 1))) error("共享格式不受支持")
        if (buffer.int != ITERATIONS) error("共享加密参数不受支持")
        val salt = ByteArray(buffer.get().toInt() and 0xff).also(buffer::get)
        val iv = ByteArray(buffer.get().toInt() and 0xff).also(buffer::get)
        val encrypted = ByteArray(buffer.remaining()).also(buffer::get)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, deriveKey(password, salt), GCMParameterSpec(128, iv))
        return cipher.doFinal(encrypted)
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, 256)
        val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(bytes, "AES")
    }

    internal fun entryJson(entry: LedgerEntry) = JSONObject().apply {
        put("title", entry.title)
        put("amountCents", entry.amountCents)
        put("type", entry.type.value)
        put("category", entry.category)
        if (entry.multiLevelCategories.isNotEmpty()) put("multiLevelCategories", JSONArray(entry.multiLevelCategories))
        put("incomeSource", entry.incomeSource ?: JSONObject.NULL)
        put("placeName", entry.placeName ?: JSONObject.NULL)
        put("routeOrigin", entry.routeOrigin ?: JSONObject.NULL)
        put("routeDestination", entry.routeDestination ?: JSONObject.NULL)
        put("note", entry.note)
        put("timestamp", entry.timestamp)
    }

    internal fun entryFromJson(json: JSONObject) = LedgerEntry(
        title = json.getString("title").take(300),
        amountCents = json.getLong("amountCents").coerceAtLeast(0),
        type = EntryType.from(json.getString("type")),
        category = json.optString("category", "other"),
        incomeSource = json.optString("incomeSource").takeIf { it.isNotBlank() && it != "null" },
        placeName = json.optString("placeName").takeIf { it.isNotBlank() && it != "null" },
        routeOrigin = json.optString("routeOrigin").takeIf { it.isNotBlank() && it != "null" },
        routeDestination = json.optString("routeDestination").takeIf { it.isNotBlank() && it != "null" },
        note = json.optString("note", "").take(300),
        timestamp = json.getLong("timestamp"),
        multiLevelCategories = json.optJSONArray("multiLevelCategories")?.let { tags ->
            List(tags.length()) { tags.optString(it) }
        }.orEmpty()
    ).withMultiExpenseTags()

    private fun logAttempt(action: String, shareId: String, success: Boolean, error: Throwable?) {
        runCatching {
            val body = JSONObject().apply {
                put("action", action)
                put("success", success)
                put("timestamp", System.currentTimeMillis())
                put("shareIdPrefix", shareId.take(12))
                put("appVersion", BuildConfig.VERSION_NAME)
                put("androidSdk", Build.VERSION.SDK_INT)
                put("error", if (success) JSONObject.NULL else error?.javaClass?.simpleName ?: "Unknown")
            }.toString().toByteArray(Charsets.UTF_8)
            uploadBytes("$LOG_DIR/${System.currentTimeMillis()}-${UUID.randomUUID()}.json", body, overwrite = false)
        }
    }

    private fun uploadBytes(path: String, bytes: ByteArray, overwrite: Boolean) {
        val connection = (URL("$BASE_URL/api/fs/put").openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            requestMethod = "PUT"
            doOutput = true
            setFixedLengthStreamingMode(bytes.size)
            setRequestProperty("File-Path", encodePath(path))
            setRequestProperty("As-Task", "false")
            setRequestProperty("Overwrite", overwrite.toString())
            setRequestProperty("Content-Type", "application/octet-stream")
            setRequestProperty("User-Agent", "single-entry-android/${BuildConfig.VERSION_NAME}")
        }
        try {
            connection.outputStream.use { it.write(bytes) }
            val body = (if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val response = runCatching { JSONObject(body) }.getOrNull()
            if (connection.responseCode !in 200..299 || response?.optInt("code", 500) != 200) {
                val message = response?.optString("message").orEmpty()
                if (message.contains("exists", true)) error("同名共享账单已经存在，请换一个名称或密码")
                error("云端暂时无法保存共享账单")
            }
        } finally { connection.disconnect() }
    }

    private fun removeFile(fileName: String) {
        val connection = (URL("$BASE_URL/api/fs/remove").openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("User-Agent", "single-entry-android/${BuildConfig.VERSION_NAME}")
        }
        try {
            val body = JSONObject().put("dir", SHARE_DIR).put("names", JSONArray().put(fileName)).toString()
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val responseBody = (if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val response = runCatching { JSONObject(responseBody) }.getOrNull()
            if (connection.responseCode !in 200..299 || response?.optInt("code", 500) != 200) {
                error("云端暂时无法删除共享账单")
            }
        } finally { connection.disconnect() }
    }

    private fun resolveRawUrl(path: String): String {
        val connection = (URL("$BASE_URL/api/fs/get").openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("User-Agent", "single-entry-android/${BuildConfig.VERSION_NAME}")
        }
        return try {
            connection.outputStream.use { it.write(JSONObject().put("path", path).put("password", "").toString().toByteArray()) }
            val response = JSONObject(connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
            if (response.optInt("code") != 200) error("账单名称或密码不正确")
            response.getJSONObject("data").getString("raw_url")
        } finally { connection.disconnect() }
    }

    private fun download(url: String): ByteArray {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "single-entry-android/${BuildConfig.VERSION_NAME}")
        }
        return try {
            if (connection.responseCode !in 200..299) error("共享账单不可用")
            connection.inputStream.use { it.readBytes().also { bytes -> if (bytes.size > 5_000_000) error("共享账单过大") } }
        } finally { connection.disconnect() }
    }

    private fun encodePath(path: String): String = URLEncoder.encode(path, "UTF-8")
        .replace("+", "%20").replace("%2F", "/", ignoreCase = true)
}

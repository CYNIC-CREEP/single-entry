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
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object SharedBillManager {
    private val client = projectCloudClient
    private const val MAX_SHARE_BYTES = 5_000_000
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
        replaceId: String? = null
    ): Result<SharedBillRecord> = withContext(Dispatchers.IO) {
        val normalizedName = runCatching { validate(name, password, replaceId) }.getOrElse { return@withContext Result.failure(it) }
        val id = shareIdForCredentials(normalizedName, password)
        val overwrite = replaceId != null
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
            require(envelope.size <= MAX_SHARE_BYTES) { "共享账单过大，请缩小日期范围" }
            client.uploadShare(id, envelope, overwrite)
            SharedBillRecord(id, normalizedName, rangeStart, rangeEnd, createdAt, expiresAt, entries.size)
        }.also { result ->
            logAttempt("upload", id, result.isSuccess, result.exceptionOrNull())
        }
    }

    suspend fun extend(record: SharedBillRecord, password: String, expiresAt: Long): Result<SharedBillRecord> = withContext(Dispatchers.IO) {
        val normalizedName = runCatching { validate(record.name, password, record.id) }.getOrElse { return@withContext Result.failure(it) }
        val id = record.id
        runCatching {
            if (expiresAt <= System.currentTimeMillis()) error("新的失效时间必须晚于现在")
            val root = readPayload(normalizedName, password, checkExpiry = false)
            root.put("formatVersion", 2)
            root.put("expiresAt", expiresAt)
            val entries = root.getJSONArray("entries")
            val envelope = encryptForStorage(root.toString().toByteArray(Charsets.UTF_8), password)
            require(envelope.size <= MAX_SHARE_BYTES) { "共享账单过大，请缩小日期范围" }
            client.uploadShare(id, envelope, overwrite = true)
            recordFromPayload(id, root, entries.length())
        }.also { result -> logAttempt("extend", id, result.isSuccess, result.exceptionOrNull()) }
    }

    suspend fun delete(record: SharedBillRecord, password: String): Result<Unit> = withContext(Dispatchers.IO) {
        val normalizedName = runCatching { validate(record.name, password, record.id) }.getOrElse { return@withContext Result.failure(it) }
        val id = record.id
        runCatching {
            readPayload(normalizedName, password, checkExpiry = false)
            client.removeShare(id)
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
        }.also { result -> logAttempt("receive", id, result.isSuccess, result.exceptionOrNull()) }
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
        val rawUrl = client.resolveShareDownloadUrl(id)
        val envelope = download(rawUrl)
        val root = try {
            JSONObject(String(decryptFromStorage(envelope, password), Charsets.UTF_8))
        } catch (_: javax.crypto.AEADBadTagException) {
            error("账单名称或密码不正确")
        }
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

    internal fun validate(name: String, password: String, expectedId: String? = null): String {
        val cleanName = name.trim().replace(Regex("\\s+"), " ")
        require(cleanName.length in 2..40) { "账单名称需要 2–40 个字符" }
        require(password.length in 6..64) { "密码至少需要 6 个字符" }
        // A valid password for a different share with the same name must not switch the target.
        require(expectedId == null || shareIdForCredentials(cleanName, password) == expectedId) {
            "密码与当前选中的共享账单不匹配"
        }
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
        if (error is CloudUnavailableException || error is kotlinx.coroutines.CancellationException) return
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
            client.uploadShareLog(body)
        }
    }

    // Direct storage requests never receive the project session.
    private fun download(url: String): ByteArray {
        var target = url
        try {
            repeat(5) {
                if (!isSecureCloudUrl(target)) throw CloudUnavailableException()
                val connection = (URL(target).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5_000
                    readTimeout = 12_000
                    instanceFollowRedirects = false
                    setRequestProperty("User-Agent", "single-entry-android/${BuildConfig.VERSION_NAME}")
                }
                try {
                    when (connection.responseCode) {
                        in 200..299 -> {
                            if (connection.contentType.orEmpty().startsWith("text/html", ignoreCase = true)) {
                                throw CloudUnavailableException()
                            }
                            return connection.inputStream.use { readShareBytes(it) }
                        }
                        301, 302, 303, 307, 308 -> {
                            val next = connection.getHeaderField("Location") ?: throw CloudUnavailableException()
                            target = URL(URL(target), next).toString()
                        }
                        else -> throw CloudUnavailableException()
                    }
                } finally {
                    connection.disconnect()
                }
            }
        } catch (failure: IOException) {
            throw CloudUnavailableException(failure)
        }
        throw CloudUnavailableException()
    }

    internal fun readShareBytes(input: InputStream): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val remaining = MAX_SHARE_BYTES - output.size()
            val count = input.read(buffer, 0, minOf(buffer.size, remaining + 1))
            if (count < 0) return output.toByteArray()
            check(count <= remaining) { "共享账单过大" }
            output.write(buffer, 0, count)
        }
    }
}

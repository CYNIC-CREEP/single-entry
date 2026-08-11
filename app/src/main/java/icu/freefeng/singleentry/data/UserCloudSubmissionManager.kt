package icu.freefeng.singleentry.data

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import icu.freefeng.singleentry.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

data class ProblemIssueDraft(val text: String, val imageUris: List<Uri>)

/** Anonymous, upload-only channel for recognition corrections and user reports. */
object UserCloudSubmissionManager {
    private const val BASE_URL = "https://pan.freefeng.icu"
    // The cloud directory is intentionally configured as OpenList's anonymous
    // write-only drop area. Keeping credentials out of the APK prevents user
    // reports from exposing the administrator account on a rooted device.
    private const val LOG_DIR = "/lanzou/Myapp/single entry/cloud/日志"
    private const val FEEDBACK_DIR = "/lanzou/Myapp/single entry/cloud/反馈"
    private const val MAX_IMAGE_BYTES = 10 * 1024 * 1024
    private const val MAX_IMAGES_PER_ISSUE = 5
    private const val MAX_ISSUES = 20

    suspend fun uploadCorrections(records: List<TagCorrectionRecord>): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(records.isNotEmpty()) { "没有等待上传的标签纠错日志" }
            val uploadId = uploadId()
            val body = JSONObject().apply {
                put("schemaVersion", 1)
                put("kind", "tag-corrections")
                put("createdAt", System.currentTimeMillis())
                put("appVersion", BuildConfig.VERSION_NAME)
                put("appVersionCode", BuildConfig.VERSION_CODE)
                put("androidSdk", Build.VERSION.SDK_INT)
                put("records", JSONArray().apply {
                    records.forEach { record ->
                        put(JSONObject().apply {
                            put("id", record.id)
                            put("entryType", record.entryType)
                            put("title", record.title)
                            put("note", record.note)
                            put("beforeCategories", JSONArray(record.beforeCategories))
                            put("afterCategories", JSONArray(record.afterCategories))
                            put("multiLevelEnabled", record.multiLevelEnabled)
                            put("correctedAt", record.correctedAt)
                        })
                    }
                })
            }.toString(2).toByteArray(Charsets.UTF_8)
            uploadBytes("$LOG_DIR/tag-corrections-$uploadId.json", body, "application/json")
        }
    }

    suspend fun uploadProblems(context: Context, drafts: List<ProblemIssueDraft>): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val issues = drafts.take(MAX_ISSUES).mapIndexedNotNull { index, draft ->
                val text = draft.text.trim().take(2_000)
                if (text.isBlank() && draft.imageUris.isEmpty()) return@mapIndexedNotNull null
                Triple(index + 1, text, draft.imageUris.take(MAX_IMAGES_PER_ISSUE))
            }
            require(issues.isNotEmpty()) { "请至少填写一个问题或添加一张图片" }
            val uploadId = uploadId()
            val metadata = JSONArray()
            issues.forEach { (number, text, imageUris) ->
                val remoteImages = JSONArray()
                imageUris.forEachIndexed { imageIndex, uri ->
                    val mimeType = context.contentResolver.getType(uri).orEmpty().ifBlank { "image/jpeg" }
                    require(mimeType.startsWith("image/")) { "只能上传图片" }
                    val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
                        ?.takeIf { it.matches(Regex("[a-zA-Z0-9]{2,5}")) }
                        ?: "jpg"
                    val remoteName = "problem-$uploadId-${number}-${imageIndex + 1}.$extension"
                    val bytes = readLimited(context, uri)
                    uploadBytes("$FEEDBACK_DIR/$remoteName", bytes, mimeType)
                    remoteImages.put(JSONObject().apply {
                        put("file", remoteName)
                        put("originalName", displayName(context, uri))
                        put("mimeType", mimeType)
                    })
                }
                metadata.put(JSONObject().apply {
                    put("number", number)
                    put("text", text)
                    put("images", remoteImages)
                })
            }
            val body = JSONObject().apply {
                put("schemaVersion", 1)
                put("kind", "problem-feedback")
                put("createdAt", System.currentTimeMillis())
                put("appVersion", BuildConfig.VERSION_NAME)
                put("appVersionCode", BuildConfig.VERSION_CODE)
                put("androidSdk", Build.VERSION.SDK_INT)
                put("issues", metadata)
            }.toString(2).toByteArray(Charsets.UTF_8)
            uploadBytes("$FEEDBACK_DIR/problem-$uploadId.json", body, "application/json")
        }
    }

    private fun readLimited(context: Context, uri: Uri): ByteArray {
        val input = context.contentResolver.openInputStream(uri) ?: error("无法读取所选图片")
        return input.use { stream ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(16 * 1024)
            var total = 0
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                total += count
                require(total <= MAX_IMAGE_BYTES) { "单张图片不能超过 10 MB" }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        }
    }

    private fun displayName(context: Context, uri: Uri): String = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0).take(160) else null
        }
    }.getOrNull().orEmpty()

    private fun uploadBytes(path: String, bytes: ByteArray, contentType: String) {
        val connection = (URL("$BASE_URL/api/fs/put").openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 45_000
            requestMethod = "PUT"
            doOutput = true
            setFixedLengthStreamingMode(bytes.size)
            setRequestProperty("File-Path", encodePath(path))
            setRequestProperty("As-Task", "false")
            setRequestProperty("Overwrite", "false")
            setRequestProperty("Content-Type", contentType)
            setRequestProperty("User-Agent", "single-entry-android/${BuildConfig.VERSION_NAME}")
        }
        try {
            connection.outputStream.use { it.write(bytes) }
            val responseBody = (if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val response = runCatching { JSONObject(responseBody) }.getOrNull()
            if (connection.responseCode !in 200..299 || response?.optInt("code", 500) != 200) {
                error(response?.optString("message").orEmpty().ifBlank { "云端暂时无法保存，请稍后重试" })
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun encodePath(path: String): String = URLEncoder.encode(path, "UTF-8")
        .replace("+", "%20").replace("%2F", "/", ignoreCase = true)

    private fun uploadId(): String = "${System.currentTimeMillis()}-${UUID.randomUUID().toString().take(8)}"
}

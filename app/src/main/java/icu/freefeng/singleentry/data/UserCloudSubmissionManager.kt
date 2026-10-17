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
import java.util.UUID

data class ProblemIssueDraft(val text: String, val imageUris: List<Uri>)

/** Project-scoped public submission channel; administrative credentials never enter the app. */
object UserCloudSubmissionManager {
    private const val LOG_DIR = CLOUD_LOG_DIR
    private const val FEEDBACK_DIR = CLOUD_FEEDBACK_DIR
    private val client = CloudSubmissionClient()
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

    suspend fun uploadProblems(context: Context, drafts: List<ProblemIssueDraft>): Result<ProblemFeedbackHistory> = withContext(Dispatchers.IO) {
        runCatching {
            val issues = drafts.take(MAX_ISSUES).mapIndexedNotNull { index, draft ->
                val text = draft.text.trim().take(2_000)
                if (text.isBlank() && draft.imageUris.isEmpty()) return@mapIndexedNotNull null
                Triple(index + 1, text, draft.imageUris.take(MAX_IMAGES_PER_ISSUE))
            }
            require(issues.isNotEmpty()) { "请至少填写一个问题或添加一张图片" }
            val uploadId = uploadId()
            val historyIssues = issues.map { (number, text, imageUris) ->
                val remoteImages = mutableListOf<ProblemHistoryImage>()
                imageUris.forEachIndexed { imageIndex, uri ->
                    val mimeType = context.contentResolver.getType(uri).orEmpty().ifBlank { "image/jpeg" }
                    require(mimeType.startsWith("image/")) { "只能上传图片" }
                    val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
                        ?.takeIf { it.matches(Regex("[a-zA-Z0-9]{2,5}")) }
                        ?: "jpg"
                    val remoteName = "problem-$uploadId-${number}-${imageIndex + 1}.$extension"
                    val bytes = readLimited(context, uri)
                    uploadBytes("$FEEDBACK_DIR/$remoteName", bytes, mimeType)
                    remoteImages += ProblemHistoryImage(
                        file = remoteName,
                        originalName = displayName(context, uri),
                        mimeType = mimeType
                    )
                }
                ProblemHistoryIssue(number = number, text = text, images = remoteImages)
            }
            val record = ProblemFeedbackHistory(
                uploadId = uploadId,
                remoteName = "problem-$uploadId.json",
                createdAt = System.currentTimeMillis(),
                appVersion = BuildConfig.VERSION_NAME,
                issues = historyIssues
            )
            uploadProblemRecord(record, overwrite = false)
            ProblemFeedbackHistoryStore.upsert(context, record)
            record
        }
    }

    fun loadProblemHistory(context: Context): List<ProblemFeedbackHistory> =
        ProblemFeedbackHistoryStore.load(context)

    suspend fun refreshProblemHistory(context: Context): ProblemHistoryRefreshResult = withContext(Dispatchers.IO) {
        refreshProblemRecords(ProblemFeedbackHistoryStore.load(context), client::readProblem) {
            ProblemFeedbackHistoryStore.upsert(context, it)
        }
    }

    suspend fun updateProblem(
        context: Context,
        uploadId: String,
        issueTexts: List<String>
    ): Result<ProblemFeedbackHistory> = withContext(Dispatchers.IO) {
        runCatching {
            val current = ProblemFeedbackHistoryStore.load(context).first { it.uploadId == uploadId }
            require(current.status == ProblemFeedbackStatus.PENDING) { "已完成的问题不能再修改" }
            require(mergeRemoteProblem(current, client.readProblem(current.remoteName)).status == ProblemFeedbackStatus.PENDING) {
                "云端已完成此反馈，请刷新状态；不能再修改"
            }
            val updatedIssues = current.issues.mapIndexed { index, issue ->
                issue.copy(text = issueTexts.getOrNull(index).orEmpty().trim().take(2_000))
            }
            require(updatedIssues.any { it.text.isNotBlank() || it.images.isNotEmpty() }) { "请至少保留一个问题" }
            val updated = current.copy(issues = updatedIssues)
            uploadProblemRecord(updated, overwrite = true)
            ProblemFeedbackHistoryStore.upsert(context, updated)
            updated
        }
    }

    suspend fun deleteProblem(context: Context, uploadId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val current = ProblemFeedbackHistoryStore.load(context).first { it.uploadId == uploadId }
            require(current.status == ProblemFeedbackStatus.PENDING) { "已完成的问题不能删除" }
            require(mergeRemoteProblem(current, client.readProblem(current.remoteName)).status == ProblemFeedbackStatus.PENDING) {
                "云端已完成此反馈，请刷新状态；不能再删除"
            }
            uploadProblemRecord(current, overwrite = true, status = "deleted")
            ProblemFeedbackHistoryStore.remove(context, uploadId)
        }
    }

    private fun uploadProblemRecord(
        record: ProblemFeedbackHistory,
        overwrite: Boolean,
        status: String = record.status.value
    ) {
        val body = JSONObject().apply {
            put("schemaVersion", 2)
            put("kind", "problem-feedback")
            put("uploadId", record.uploadId)
            put("createdAt", record.createdAt)
            put("updatedAt", System.currentTimeMillis())
            put("appVersion", record.appVersion)
            put("appVersionCode", BuildConfig.VERSION_CODE)
            put("androidSdk", Build.VERSION.SDK_INT)
            put("status", status)
            put("issues", record.issues.toJson())
        }.toString(2).toByteArray(Charsets.UTF_8)
        uploadBytes("$FEEDBACK_DIR/${record.remoteName}", body, "application/json", overwrite)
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

    private fun uploadBytes(path: String, bytes: ByteArray, contentType: String, overwrite: Boolean = false) {
        client.upload(path, bytes, contentType, overwrite)
    }

    private fun uploadId(): String = "${System.currentTimeMillis()}-${UUID.randomUUID().toString().take(8)}"
}

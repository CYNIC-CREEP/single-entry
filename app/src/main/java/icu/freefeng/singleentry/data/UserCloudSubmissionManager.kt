package icu.freefeng.singleentry.data

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import icu.freefeng.singleentry.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.UUID

data class ProblemIssueDraft(val text: String, val imageUris: List<Uri>)

/** Project-scoped public submission channel; administrative credentials never enter the app. */
object UserCloudSubmissionManager {
    private const val LOG_DIR = CLOUD_LOG_DIR
    private const val FEEDBACK_DIR = CLOUD_FEEDBACK_DIR
    private val client = CloudSubmissionClient()
    private val historyOperations = Mutex()
    private const val MAX_IMAGE_BYTES = 10 * 1024 * 1024
    private const val MAX_IMAGES_PER_ISSUE = 5
    private const val MAX_ISSUES = 20

    suspend fun uploadCorrections(records: List<TagCorrectionRecord>): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val upload = buildTagAliasUpload(records)
            uploadBytes("$LOG_DIR/${upload.fileName}", upload.bytes, "application/json", overwrite = true)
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
            historyOperations.withLock { ProblemFeedbackHistoryStore.upsert(context, record) }
            record
        }
    }

    fun loadProblemHistory(context: Context): List<ProblemFeedbackHistory> =
        ProblemFeedbackHistoryStore.load(context)

    suspend fun refreshProblemHistory(context: Context): ProblemHistoryRefreshResult = withContext(Dispatchers.IO) {
        historyOperations.withLock {
            refreshProblemRecords(
                ProblemFeedbackHistoryStore.load(context),
                client::readProblem,
                save = { ProblemFeedbackHistoryStore.upsert(context, it) },
                remove = { ProblemFeedbackHistoryStore.remove(context, it) }
            )
        }
    }

    suspend fun updateProblem(
        context: Context,
        uploadId: String,
        issueTexts: List<String>
    ): Result<ProblemFeedbackHistory> = withContext(Dispatchers.IO) {
        historyOperations.withLock {
            runCatching {
                val (current, remote) = readEditableProblem(context, uploadId)
                require(issueTexts.size == current.issues.size) { "反馈内容已变更，请重新编辑" }
                val updatedIssues = current.issues.mapIndexed { index, issue ->
                    issue.copy(text = issueTexts[index].trim().take(2_000))
                }
                require(updatedIssues.any { it.text.isNotBlank() || it.images.isNotEmpty() }) { "请至少保留一个问题" }
                val updated = current.copy(issues = updatedIssues)
                remote.replaceProblemIssueTexts(updatedIssues)
                uploadProblemRevision(current, remote)
                ProblemFeedbackHistoryStore.upsert(context, updated)
                updated
            }
        }
    }

    suspend fun deleteProblem(context: Context, uploadId: String): Result<Unit> = withContext(Dispatchers.IO) {
        historyOperations.withLock {
            runCatching {
                val (current, remote) = readEditableProblem(context, uploadId)
                uploadProblemRevision(current, remote.put("status", ProblemFeedbackStatus.DELETED.value))
                ProblemFeedbackHistoryStore.remove(context, uploadId)
            }
        }
    }

    private fun readEditableProblem(context: Context, uploadId: String): Pair<ProblemFeedbackHistory, JSONObject> {
        val current = ProblemFeedbackHistoryStore.load(context).firstOrNull { it.uploadId == uploadId }
            ?: error("此反馈已不存在")
        require(current.status.allowsSubmitterChanges) { "此反馈已解决" }
        val remote = client.readProblem(current.remoteName)
        val latest = mergeRemoteProblem(current, remote)
        if (latest.status == ProblemFeedbackStatus.DELETED) {
            ProblemFeedbackHistoryStore.remove(context, uploadId)
            error("此反馈已删除")
        }
        if (latest != current) ProblemFeedbackHistoryStore.upsert(context, latest)
        require(latest.status.allowsSubmitterChanges) { "此反馈已解决" }
        require(latest.issues == current.issues) { "云端反馈内容已变更，请核对后重试" }
        return latest to remote
    }

    private fun uploadProblemRevision(record: ProblemFeedbackHistory, remote: JSONObject) {
        val body = remote.put("updatedAt", System.currentTimeMillis()).toString(2).toByteArray(Charsets.UTF_8)
        uploadBytes("$FEEDBACK_DIR/${record.remoteName}", body, "application/json", overwrite = true)
    }

    private fun uploadProblemRecord(record: ProblemFeedbackHistory, overwrite: Boolean) {
        val body = JSONObject().apply {
            put("schemaVersion", 2)
            put("kind", "problem-feedback")
            put("uploadId", record.uploadId)
            put("createdAt", record.createdAt)
            put("updatedAt", System.currentTimeMillis())
            put("appVersion", record.appVersion)
            put("appVersionCode", BuildConfig.VERSION_CODE)
            put("androidSdk", Build.VERSION.SDK_INT)
            put("status", record.status.value)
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

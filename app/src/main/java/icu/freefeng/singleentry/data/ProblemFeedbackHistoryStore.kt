package icu.freefeng.singleentry.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class ProblemFeedbackStatus(val value: String) {
    PENDING("pending"),
    PROCESSING("processing"),
    COMPLETED("completed"),
    DELETED("deleted");

    internal val allowsSubmitterChanges: Boolean
        get() = this == PENDING || this == PROCESSING

    companion object {
        fun from(value: String): ProblemFeedbackStatus = fromOrNull(value) ?: PENDING

        internal fun fromOrNull(value: String): ProblemFeedbackStatus? =
            when (value.trim().lowercase().replace(' ', '_').replace('-', '_')) {
                "pending", "pending_review", "open", "new", "待处理", "待审核" -> PENDING
                "processing", "in_progress", "inprogress", "处理中", "正在处理" -> PROCESSING
                "completed", "complete", "processed", "done", "resolved", "finished", "closed",
                "已完成", "已解决", "已处理", "完成", "解决", "处理完成", "处理完毕" -> COMPLETED
                "deleted", "已删除" -> DELETED
                else -> null
            }
    }
}

data class ProblemHistoryImage(
    val file: String,
    val originalName: String,
    val mimeType: String
)

data class ProblemHistoryIssue(
    val number: Int,
    val text: String,
    val images: List<ProblemHistoryImage> = emptyList()
)

data class ProblemFeedbackHistory(
    val uploadId: String,
    val remoteName: String,
    val createdAt: Long,
    val appVersion: String,
    val status: ProblemFeedbackStatus = ProblemFeedbackStatus.PENDING,
    val issues: List<ProblemHistoryIssue>,
    val resolution: String = "",
    val fixedInVersion: String = "",
    val completedAt: Long? = null
)

internal object ProblemFeedbackHistoryStore {
    private const val PREFERENCES = "problem_feedback_history"
    private const val RECORDS_KEY = "records"

    @Synchronized
    fun load(context: Context): List<ProblemFeedbackHistory> {
        val raw = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .getString(RECORDS_KEY, null)
            .orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                repeat(array.length()) { index ->
                    parseLocalProblemRecord(array.optJSONObject(index))?.let(::add)
                }
            }.sortedByDescending(ProblemFeedbackHistory::createdAt)
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun upsert(context: Context, record: ProblemFeedbackHistory) {
        val records = load(context).filterNot { it.uploadId == record.uploadId } + record
        write(context, records.sortedByDescending(ProblemFeedbackHistory::createdAt))
    }

    @Synchronized
    fun remove(context: Context, uploadId: String) {
        write(context, load(context).filterNot { it.uploadId == uploadId })
    }

    private fun write(context: Context, records: List<ProblemFeedbackHistory>) {
        val array = JSONArray().apply { records.forEach { put(it.toLocalJson()) } }
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit()
            .putString(RECORDS_KEY, array.toString())
            .apply()
    }
}

internal fun parseLocalProblemRecord(json: JSONObject?): ProblemFeedbackHistory? {
    json ?: return null
    val uploadId = json.optString("uploadId")
    val remoteName = json.optString("remoteName")
    val status = ProblemFeedbackStatus.from(json.optString("status"))
    if (uploadId.isBlank() || remoteName.isBlank() || status == ProblemFeedbackStatus.DELETED) return null
    return ProblemFeedbackHistory(
        uploadId = uploadId,
        remoteName = remoteName,
        createdAt = json.optLong("createdAt"),
        appVersion = json.optString("appVersion"),
        status = status,
        issues = parseIssues(json.optJSONArray("issues")),
        resolution = json.problemStatusText("resolution"),
        fixedInVersion = json.problemStatusText("fixedInVersion"),
        completedAt = json.optLong("completedAt").takeIf { it > 0 }
    )
}

internal fun JSONObject.problemStatusText(key: String): String = (opt(key) as? String)?.trim().orEmpty()

internal fun ProblemFeedbackHistory.toLocalJson(): JSONObject = JSONObject().apply {
    put("uploadId", uploadId)
    put("remoteName", remoteName)
    put("createdAt", createdAt)
    put("appVersion", appVersion)
    put("status", status.value)
    put("issues", issues.toJson())
    if (resolution.isNotBlank()) put("resolution", resolution)
    if (fixedInVersion.isNotBlank()) put("fixedInVersion", fixedInVersion)
    completedAt?.let { put("completedAt", it) }
}

internal fun List<ProblemHistoryIssue>.toJson(): JSONArray = JSONArray().apply {
    this@toJson.forEach { issue ->
        put(JSONObject().apply {
            put("number", issue.number)
            put("text", issue.text)
            put("images", JSONArray().apply {
                issue.images.forEach { image ->
                    put(JSONObject().apply {
                        put("file", image.file)
                        put("originalName", image.originalName)
                        put("mimeType", image.mimeType)
                    })
                }
            })
        })
    }
}

internal fun parseIssues(array: JSONArray?): List<ProblemHistoryIssue> = buildList {
    array ?: return@buildList
    repeat(array.length()) { index ->
        val issue = array.optJSONObject(index) ?: return@repeat
        val images = issue.optJSONArray("images")
        add(
            ProblemHistoryIssue(
                number = issue.optInt("number", index + 1),
                text = issue.optString("text"),
                images = buildList {
                    images ?: return@buildList
                    repeat(images.length()) { imageIndex ->
                        val image = images.optJSONObject(imageIndex) ?: return@repeat
                        add(
                            ProblemHistoryImage(
                                file = image.optString("file"),
                                originalName = image.optString("originalName"),
                                mimeType = image.optString("mimeType")
                            )
                        )
                    }
                }
            )
        )
    }
}

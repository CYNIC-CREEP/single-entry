package icu.freefeng.singleentry.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class ProblemFeedbackStatus(val value: String) {
    PENDING("pending"),
    COMPLETED("completed");

    companion object {
        fun from(value: String): ProblemFeedbackStatus = when (value.lowercase()) {
            "completed", "complete", "processed", "done", "resolved", "finished", "closed" -> COMPLETED
            else -> PENDING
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
    val issues: List<ProblemHistoryIssue>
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
                    parseRecord(array.optJSONObject(index))?.let(::add)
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

    private fun parseRecord(json: JSONObject?): ProblemFeedbackHistory? {
        json ?: return null
        val uploadId = json.optString("uploadId")
        val remoteName = json.optString("remoteName")
        if (uploadId.isBlank() || remoteName.isBlank()) return null
        return ProblemFeedbackHistory(
            uploadId = uploadId,
            remoteName = remoteName,
            createdAt = json.optLong("createdAt"),
            appVersion = json.optString("appVersion"),
            status = ProblemFeedbackStatus.from(json.optString("status")),
            issues = parseIssues(json.optJSONArray("issues"))
        )
    }
}

internal fun ProblemFeedbackHistory.toLocalJson(): JSONObject = JSONObject().apply {
    put("uploadId", uploadId)
    put("remoteName", remoteName)
    put("createdAt", createdAt)
    put("appVersion", appVersion)
    put("status", status.value)
    put("issues", issues.toJson())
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

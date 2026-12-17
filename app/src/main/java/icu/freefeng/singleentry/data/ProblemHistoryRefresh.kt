package icu.freefeng.singleentry.data

import kotlinx.coroutines.CancellationException
import org.json.JSONObject

data class ProblemHistoryRefreshResult(
    val records: List<ProblemFeedbackHistory>,
    val failedRemoteNames: Set<String>,
    val serviceUnavailable: Boolean = false
)

/** No missing/unknown remote status is allowed to silently downgrade a completed local record. */
internal fun mergeRemoteProblem(local: ProblemFeedbackHistory, remote: JSONObject): ProblemFeedbackHistory {
    val remoteId = remote.optString("uploadId")
    require(remoteId.isBlank() || remoteId == local.uploadId) { "反馈记录不匹配" }
    require(remote.optString("kind").let { it.isBlank() || it == "problem-feedback" }) { "反馈记录类型不匹配" }
    val statuses = listOf("status", "feedbackStatus", "processingStatus", "state")
        .map(remote::problemStatusText)
        .filter(String::isNotBlank)
        .map { raw ->
            requireNotNull(ProblemFeedbackStatus.fromOrNull(raw)) { "暂时无法识别反馈处理状态" }
        }
    val completed = ProblemFeedbackStatus.COMPLETED in statuses || completionFlags.any { remote.optBoolean(it) }
    // Legacy “not completed” flags can coexist with an explicit in-progress state.
    val status = when {
        ProblemFeedbackStatus.DELETED in statuses -> ProblemFeedbackStatus.DELETED
        completed -> ProblemFeedbackStatus.COMPLETED
        ProblemFeedbackStatus.PROCESSING in statuses -> ProblemFeedbackStatus.PROCESSING
        ProblemFeedbackStatus.PENDING in statuses || completionFlags.any { remote.opt(it) == false } ->
            ProblemFeedbackStatus.PENDING
        else -> error("云端尚未提供反馈处理状态")
    }
    val resolved = status == ProblemFeedbackStatus.COMPLETED
    return local.copy(
        status = status,
        issues = parseIssues(remote.optJSONArray("issues")).ifEmpty { local.issues },
        resolution = if (resolved) remote.problemStatusText("resolution").ifBlank { local.resolution } else "",
        fixedInVersion = if (resolved) remote.problemStatusText("fixedInVersion").ifBlank { local.fixedInVersion } else "",
        completedAt = if (resolved) remote.optLong("completedAt").takeIf { it > 0 } ?: local.completedAt else null
    )
}

private val completionFlags = listOf("completed", "isCompleted", "resolved", "handled", "processed", "done")

internal fun refreshProblemRecords(
    records: List<ProblemFeedbackHistory>,
    read: (String) -> JSONObject,
    save: (ProblemFeedbackHistory) -> Unit,
    remove: (String) -> Unit = {}
): ProblemHistoryRefreshResult {
    val failed = mutableSetOf<String>()
    var unavailable = false
    val refreshed = records.mapNotNull { local ->
        if (unavailable) {
            failed += local.remoteName
            return@mapNotNull local
        }
        try {
            val merged = mergeRemoteProblem(local, read(local.remoteName))
            if (merged.status == ProblemFeedbackStatus.DELETED) {
                remove(local.uploadId)
                null
            } else {
                if (merged != local) save(merged)
                merged
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            // Don't repeat a connection timeout for every cached record.
            unavailable = error is CloudUnavailableException
            failed += local.remoteName
            local
        }
    }
    return ProblemHistoryRefreshResult(refreshed.sortedByDescending { it.createdAt }, failed, unavailable)
}

internal fun JSONObject.replaceProblemIssueTexts(issues: List<ProblemHistoryIssue>) {
    val source = optJSONArray("issues")
    if (source == null) {
        put("issues", issues.toJson())
        return
    }
    val items = (0 until source.length()).mapNotNull(source::optJSONObject)
    require(items.size == issues.size) { "云端问题明细已变更，请刷新后重试" }
    items.zip(issues).forEach { (item, issue) -> item.put("text", issue.text) }
}

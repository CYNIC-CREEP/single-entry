package icu.freefeng.singleentry.data

import kotlinx.coroutines.CancellationException
import org.json.JSONObject

data class ProblemHistoryRefreshResult(
    val records: List<ProblemFeedbackHistory>,
    val failedRemoteNames: Set<String>
)

/** No missing/unknown remote status is allowed to silently downgrade a completed local record. */
internal fun mergeRemoteProblem(local: ProblemFeedbackHistory, remote: JSONObject): ProblemFeedbackHistory {
    val remoteId = remote.optString("uploadId")
    require(remoteId.isBlank() || remoteId == local.uploadId) { "反馈记录不匹配" }
    require(remote.optString("kind").let { it.isBlank() || it == "problem-feedback" }) { "反馈记录类型不匹配" }
    val statuses = remoteProblemStatuses(remote)
    val status = statuses.firstOrNull().orEmpty()
    val known = setOf("pending", "completed", "complete", "processed", "done", "resolved", "finished", "closed")
    require(statuses.all { it in known }) { "暂时无法识别反馈处理状态" }
    // During the server's status migration, old `status=pending` may coexist
    // with a newer completion field. Prefer any explicit completion signal so
    // a completed report cannot remain stuck at “待处理” just because the
    // legacy field appears first in the JSON object.
    val completed = statuses.any { it in setOf("completed", "complete", "processed", "done", "resolved", "finished", "closed") } ||
        remote.optBoolean("completed") ||
        remote.optBoolean("isCompleted") ||
        remote.optBoolean("resolved") ||
        remote.optBoolean("handled") ||
        remote.optBoolean("processed") ||
        remote.optBoolean("done")
    return local.copy(
        status = when {
            completed -> ProblemFeedbackStatus.COMPLETED
            status.isNotBlank() -> ProblemFeedbackStatus.from(status)
            else -> local.status
        },
        issues = parseIssues(remote.optJSONArray("issues")).ifEmpty { local.issues }
    )
}

/**
 * The feedback service has used a few field names while its records were migrated.
 * Normalize those aliases here so an already verified record cannot appear as pending
 * merely because the old client only inspected `status`.
 */
private fun remoteProblemStatuses(remote: JSONObject): List<String> = listOf(
    remote.optString("status"),
    remote.optString("feedbackStatus"),
    remote.optString("processingStatus"),
    remote.optString("state")
).filter { it.isNotBlank() }.map { raw ->
    if (raw.any { it.code > 127 }) raw.trim() else raw.trim().lowercase()
    }.map {
        it.replace(' ', '_').replace('-', '_').let { normalized ->
            when (normalized) {
                "待处理", "待审核", "pending_review", "open", "new" -> "pending"
                "已完成", "已解决", "已处理", "完成", "解决", "处理完成", "处理完毕" -> "completed"
                else -> normalized
            }
        }
    }

internal fun refreshProblemRecords(
    records: List<ProblemFeedbackHistory>,
    read: (String) -> JSONObject,
    save: (ProblemFeedbackHistory) -> Unit
): ProblemHistoryRefreshResult {
    val failed = mutableSetOf<String>()
    val refreshed = records.map { local ->
        try { mergeRemoteProblem(local, read(local.remoteName)).also(save) }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { failed += local.remoteName; local }
    }
    return ProblemHistoryRefreshResult(refreshed.sortedByDescending { it.createdAt }, failed)
}

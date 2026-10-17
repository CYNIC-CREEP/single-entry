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
    val status = remote.optString("status").trim().lowercase()
    val known = setOf("pending", "completed", "complete", "processed", "done", "resolved")
    require(status.isBlank() || status in known) { "暂时无法识别反馈处理状态" }
    return local.copy(
        status = when {
            status.isNotBlank() -> ProblemFeedbackStatus.from(status)
            remote.optBoolean("completed") -> ProblemFeedbackStatus.COMPLETED
            else -> local.status
        },
        issues = parseIssues(remote.optJSONArray("issues")).ifEmpty { local.issues }
    )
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

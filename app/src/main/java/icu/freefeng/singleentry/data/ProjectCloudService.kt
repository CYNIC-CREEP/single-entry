package icu.freefeng.singleentry.data

import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal const val CLOUD_PAUSED = "当前功能暂停开放，请稍后重试。"

internal class CloudUnavailableException(cause: Throwable? = null) : IOException(CLOUD_PAUSED, cause)

internal val projectCloudClient = CloudSubmissionClient()

internal enum class ProjectDirectory(val path: String) {
    FEEDBACK(CLOUD_FEEDBACK_DIR),
    SHARES(CLOUD_SHARE_DIR),
    CONTRIBUTIONS(CLOUD_LOG_DIR)
}

internal suspend fun CloudSubmissionClient.directoryAvailable(directory: ProjectDirectory): Boolean =
    withContext(Dispatchers.IO) {
        try {
            checkDirectory(directory)
            true
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            false
        }
    }

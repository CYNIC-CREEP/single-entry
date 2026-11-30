package icu.freefeng.singleentry.data

import kotlinx.coroutines.CancellationException
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ProblemHistoryRefreshTest {
    private fun record(id: String = "one", status: ProblemFeedbackStatus = ProblemFeedbackStatus.PENDING) =
        ProblemFeedbackHistory(id, "$id.json", 100, "1.3.9", status, listOf(ProblemHistoryIssue(1, "原始反馈")))

    @Test fun completedCloudStatusReplacesPendingAndRetainsText() {
        val result = mergeRemoteProblem(record(), JSONObject("""{"uploadId":"one","status":"completed"}"""))
        assertEquals(ProblemFeedbackStatus.COMPLETED, result.status)
        assertEquals("原始反馈", result.issues.single().text)
    }

    @Test fun legacyCompletedFlagWorksAndMissingFieldsCannotDowngradeCompletedCache() {
        assertEquals(ProblemFeedbackStatus.COMPLETED, mergeRemoteProblem(record(), JSONObject("""{"completed":true}""")).status)
        assertEquals(ProblemFeedbackStatus.COMPLETED,
            mergeRemoteProblem(record(status = ProblemFeedbackStatus.COMPLETED), JSONObject("{}")).status)
    }

    @Test fun migratedStatusAliasesAndCompletionFlagsShowAsCompleted() {
        listOf(
            """{"feedbackStatus":"resolved"}""",
            """{"processingStatus":"已处理"}""",
            """{"state":"closed"}""",
            """{"isCompleted":true}""",
            """{"handled":true}"""
        ).forEach { json ->
            assertEquals(ProblemFeedbackStatus.COMPLETED,
                mergeRemoteProblem(record(), JSONObject(json)).status)
        }
    }

    @Test fun pendingAliasesRemainPending() {
        listOf(
            """{"feedbackStatus":"待处理"}""",
            """{"state":"open"}""",
            """{"status":"new"}"""
        ).forEach { json ->
            assertEquals(ProblemFeedbackStatus.PENDING,
                mergeRemoteProblem(record(), JSONObject(json)).status)
        }
    }

    @Test fun explicitCompletionWinsWhenLegacyPendingFieldCoexists() {
        assertEquals(
            ProblemFeedbackStatus.COMPLETED,
            mergeRemoteProblem(
                record(),
                JSONObject("""{"status":"pending","processingStatus":"completed"}""")
            ).status
        )
        assertEquals(
            ProblemFeedbackStatus.COMPLETED,
            mergeRemoteProblem(
                record(),
                JSONObject("""{"status":"pending","completed":true}""")
            ).status
        )
    }

    @Test fun chineseCompletedStatusAndClosedAliasShowAsCompleted() {
        listOf(
            """{"processingStatus":"已解决"}""",
            """{"state":"closed"}"""
        ).forEach { json ->
            assertEquals(ProblemFeedbackStatus.COMPLETED,
                mergeRemoteProblem(record(), JSONObject(json)).status)
        }
    }

    @Test fun invalidOrWrongRecordIsNotReportedAsASuccessfulSync() {
        listOf("""{"uploadId":"someone-else","status":"completed"}""",
            """{"kind":"tag-corrections"}""", """{"status":"unknown"}""").forEach { json ->
            assertTrue(runCatching { mergeRemoteProblem(record(), JSONObject(json)) }.isFailure)
        }
    }

    @Test fun partialFailureRetainsCacheAndExplicitlyReportsWhichRecordFailed() {
        val saved = mutableListOf<ProblemFeedbackHistory>()
        val result = refreshProblemRecords(listOf(record(), record("two")), { name ->
            if (name == "two.json") error("network unavailable")
            JSONObject("""{"status":"completed"}""")
        }, saved::add)
        assertEquals(setOf("two.json"), result.failedRemoteNames)
        assertEquals(ProblemFeedbackStatus.COMPLETED, result.records.first { it.uploadId == "one" }.status)
        assertEquals(ProblemFeedbackStatus.PENDING, result.records.first { it.uploadId == "two" }.status)
        assertEquals(listOf("one"), saved.map { it.uploadId })
    }

    @Test fun cancellationIsNotConvertedToAStaleSuccess() {
        assertTrue(runCatching {
            refreshProblemRecords(listOf(record()), { throw CancellationException() }, {})
        }.exceptionOrNull() is CancellationException)
    }
}

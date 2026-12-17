package icu.freefeng.singleentry.data

import kotlinx.coroutines.CancellationException
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ProblemHistoryRefreshTest {
    private fun record(id: String = "one", status: ProblemFeedbackStatus = ProblemFeedbackStatus.PENDING) =
        ProblemFeedbackHistory(id, "$id.json", 100, "1.3.9", status, listOf(ProblemHistoryIssue(1, "原始反馈")))

    @Test fun oneOutagePreservesAllCachedRecordsWithoutWaitingForEveryTimeout() {
        val local = listOf(record("one"), record("two", ProblemFeedbackStatus.COMPLETED))
        var calls = 0
        val result = refreshProblemRecords(local,
            read = { calls++; throw CloudUnavailableException() },
            save = { fail("offline refresh must not overwrite local feedback") })
        assertEquals(1, calls)
        assertTrue(result.serviceUnavailable)
        assertEquals(local, result.records)
        assertEquals(setOf("one.json", "two.json"), result.failedRemoteNames)
    }

    @Test fun completedCloudStatusReplacesPendingAndRetainsText() {
        val result = mergeRemoteProblem(record(), JSONObject("""{"uploadId":"one","status":"completed"}"""))
        assertEquals(ProblemFeedbackStatus.COMPLETED, result.status)
        assertEquals("原始反馈", result.issues.single().text)
    }

    @Test fun authorResolutionAndReleaseDetailsSurviveCacheRoundTrip() {
        val original = record().copy(issues = listOf(
            ProblemHistoryIssue(1, "原始反馈", listOf(ProblemHistoryImage("problem.jpg", "原图.jpg", "image/jpeg")))
        ))
        val merged = mergeRemoteProblem(original, JSONObject("""
            {"status":"completed","resolution":"已修复识别","fixedInVersion":"1.5.0","completedAt":1792213546913}
        """))
        assertEquals("已修复识别", merged.resolution)
        assertEquals("1.5.0", merged.fixedInVersion)
        assertEquals(1792213546913L, merged.completedAt)
        assertEquals(original.issues, merged.issues)
        assertEquals(merged, parseLocalProblemRecord(merged.toLocalJson()))
    }

    @Test fun legacyCompletedFlagWorks() {
        assertEquals(ProblemFeedbackStatus.COMPLETED, mergeRemoteProblem(record(), JSONObject("""{"completed":true}""")).status)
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

    @Test fun processingAliasesReplacePendingAndSurviveCacheRoundTrip() {
        listOf("processing", "in_progress", "in-progress", "处理中", "正在处理").forEach { alias ->
            val record = mergeRemoteProblem(record(), JSONObject().put("status", alias))
            assertEquals(ProblemFeedbackStatus.PROCESSING, record.status)
            assertTrue(record.status.allowsSubmitterChanges)
            assertEquals("processing", record.toLocalJson().getString("status"))
            assertEquals(record, parseLocalProblemRecord(record.toLocalJson()))
        }
    }

    @Test fun processingPrecedesLegacyPendingWhileCompletionAndDeletionAreAuthoritative() {
        val remote = JSONObject("""{"status":"pending","processingStatus":"处理中","completed":false}""")
        assertEquals(ProblemFeedbackStatus.PROCESSING, mergeRemoteProblem(record(), remote).status)
        remote.put("completed", true)
        assertEquals(ProblemFeedbackStatus.COMPLETED, mergeRemoteProblem(record(), remote).status)
        remote.put("status", "deleted")
        assertEquals(ProblemFeedbackStatus.DELETED, mergeRemoteProblem(record(), remote).status)
        assertFalse(ProblemFeedbackStatus.DELETED.allowsSubmitterChanges)
        assertFalse(ProblemFeedbackStatus.COMPLETED.allowsSubmitterChanges)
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

    @Test fun legacyCloudRecordWithoutStatusIsNotReportedAsVerified() {
        val local = record(status = ProblemFeedbackStatus.COMPLETED).copy(resolution = "上次处理说明")
        val result = refreshProblemRecords(listOf(local), {
            JSONObject("""{"schemaVersion":1,"kind":"problem-feedback","issues":[{"number":1,"text":"云端正文"}]}""")
        }, { fail("Missing cloud status must not overwrite the cached record") })
        assertEquals(setOf(local.remoteName), result.failedRemoteNames)
        assertEquals(listOf(local), result.records)
    }

    @Test fun explicitRemoteDeletionRemovesCachedRecordWithoutTouchingOtherFeedback() {
        val active = record("active")
        val removed = mutableListOf<String>()
        val result = refreshProblemRecords(listOf(active, record("deleted")), { name ->
            JSONObject().put("status", if (name == "deleted.json") "deleted" else "pending")
        }, save = { fail("Neither record needs a cache write") }, remove = removed::add)
        assertTrue(result.failedRemoteNames.isEmpty())
        assertEquals(listOf(active), result.records)
        assertEquals(listOf("deleted"), removed)
    }

    @Test fun editingChangesOnlyIssueTextAndKeepsCloudMetadataAndAttachments() {
        val remote = JSONObject("""
            {"schemaVersion":2,"appVersionCode":25,"status":"pending","issues":[
              {"number":2,"text":"旧正文","images":[{"file":"problem.jpg","width":500}],"authorNote":"处理记录"}
            ]}
        """)
        remote.replaceProblemIssueTexts(listOf(ProblemHistoryIssue(2, "新正文")))
        val issue = remote.getJSONArray("issues").getJSONObject(0)
        assertEquals("新正文", issue.getString("text"))
        assertEquals(25, remote.getInt("appVersionCode"))
        assertEquals("pending", remote.getString("status"))
        assertEquals("处理记录", issue.getString("authorNote"))
        assertEquals(500, issue.getJSONArray("images").getJSONObject(0).getInt("width"))
    }

    @Test fun editingProcessingFeedbackRetainsStatusAndReviewTimestamp() {
        val remote = JSONObject("""
            {"status":"processing","processingAt":1792213546913,"issues":[{"number":1,"text":"原始反馈"}]}
        """)
        remote.replaceProblemIssueTexts(listOf(ProblemHistoryIssue(1, "新正文")))
        val merged = mergeRemoteProblem(record(), remote)
        assertEquals(ProblemFeedbackStatus.PROCESSING, merged.status)
        assertEquals("新正文", merged.issues.single().text)
        assertEquals(1792213546913L, remote.getLong("processingAt"))
    }

    @Test fun cancellationIsNotConvertedToAStaleSuccess() {
        assertTrue(runCatching {
            refreshProblemRecords(listOf(record()), { throw CancellationException() }, {})
        }.exceptionOrNull() is CancellationException)
    }
}

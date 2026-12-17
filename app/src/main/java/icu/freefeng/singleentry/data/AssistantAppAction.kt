package icu.freefeng.singleentry.data

import org.json.JSONObject
import java.time.LocalDate
import java.time.ZoneId

internal enum class AssistantPage(val label: String) {
    BUDGET("打开每月预算"),
    ANALYSIS("打开账单分析"),
    DAILY("查看每日账目"),
    TAGS("打开标签管理"),
    REVIEW_TAGS("核对标签建议"),
}

/** Only a fixed app destination and the user's scope are saved. The actual rows are re-read on tap. */
internal data class AssistantAppAction(
    val page: AssistantPage,
    val start: LocalDate? = null,
    val end: LocalDate? = null,
    val keyword: String? = null,
) {
    val label: String get() = when {
        page == AssistantPage.DAILY -> "查看 $start 账目"
        page == AssistantPage.REVIEW_TAGS && start != null -> "核对标签建议（$start 至 $end）"
        else -> page.label
    }

    fun tagReviewEntries(entries: List<LedgerEntry>, now: Long, zone: ZoneId): List<LedgerEntry> {
        require(page == AssistantPage.REVIEW_TAGS)
        val first = start?.atStartOfDay(zone)?.toInstant()?.toEpochMilli() ?: Long.MIN_VALUE
        val through = end?.plusDays(1)?.atStartOfDay(zone)?.toInstant()?.toEpochMilli() ?: Long.MAX_VALUE
        return entries.filter {
            it.type == EntryType.EXPENSE && it.timestamp <= now && it.timestamp >= first && it.timestamp < through &&
                (keyword == null || it.title.contains(keyword, ignoreCase = true))
        }
    }

    fun encode(): JSONObject = JSONObject().put("page", page.name).put("start", start?.toString())
        .put("end", end?.toString()).put("keyword", keyword)

    companion object {
        fun decode(value: JSONObject): AssistantAppAction? = runCatching {
            val page = AssistantPage.valueOf(value.getString("page"))
            val start = if (value.isNull("start")) null else LocalDate.parse(value.getString("start"))
            val end = if (value.isNull("end")) null else LocalDate.parse(value.getString("end"))
            require(page != AssistantPage.DAILY || start != null)
            require(page != AssistantPage.REVIEW_TAGS || end != null && (start == null || start <= end))
            val keyword = (value.opt("keyword") as? String)?.takeIf(String::isNotBlank)
            AssistantAppAction(page, start, end, keyword)
        }.getOrNull()
    }
}

package icu.freefeng.singleentry.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class TagCorrectionRecord(
    val id: String,
    val entryType: String,
    val title: String,
    val note: String,
    val beforeCategories: List<String>,
    val afterCategories: List<String>,
    val multiLevelEnabled: Boolean,
    val correctedAt: Long
)

/**
 * Keeps an explicit, local journal of tag corrections until the user chooses
 * “上传日志”. Amounts, ledger dates, locations and device identifiers are not
 * stored because none of them are needed to improve the recognition rules.
 */
class TagCorrectionJournal(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    private val lock = Any()

    fun append(
        entryType: EntryType,
        title: String,
        note: String,
        beforeCategories: List<String>,
        afterCategories: List<String>,
        multiLevelEnabled: Boolean
    ) {
        val before = beforeCategories.filter(String::isNotBlank).distinct()
        val after = afterCategories.filter(String::isNotBlank).distinct()
        if (before == after || after.isEmpty()) return
        val record = TagCorrectionRecord(
            id = UUID.randomUUID().toString(),
            entryType = entryType.value,
            title = title.trim().take(240),
            note = note.trim().take(240),
            beforeCategories = before,
            afterCategories = after,
            multiLevelEnabled = multiLevelEnabled,
            correctedAt = System.currentTimeMillis()
        )
        synchronized(lock) {
            val updated = (readLocked() + record).takeLast(MAX_RECORDS)
            writeLocked(updated)
        }
    }

    fun snapshot(): List<TagCorrectionRecord> = synchronized(lock) { readLocked() }

    fun remove(recordIds: Set<String>) {
        if (recordIds.isEmpty()) return
        synchronized(lock) { writeLocked(readLocked().filterNot { it.id in recordIds }) }
    }

    private fun readLocked(): List<TagCorrectionRecord> = runCatching {
        val source = preferences.getString(RECORDS_KEY, null) ?: return emptyList()
        val array = JSONArray(source)
        buildList {
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                add(
                    TagCorrectionRecord(
                        id = item.getString("id"),
                        entryType = item.optString("entryType", EntryType.EXPENSE.value),
                        title = item.optString("title"),
                        note = item.optString("note"),
                        beforeCategories = item.optJSONArray("beforeCategories").strings(),
                        afterCategories = item.optJSONArray("afterCategories").strings(),
                        multiLevelEnabled = item.optBoolean("multiLevelEnabled"),
                        correctedAt = item.optLong("correctedAt")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun writeLocked(records: List<TagCorrectionRecord>) {
        val array = JSONArray().apply {
            records.forEach { record ->
                put(JSONObject().apply {
                    put("id", record.id)
                    put("entryType", record.entryType)
                    put("title", record.title)
                    put("note", record.note)
                    put("beforeCategories", JSONArray(record.beforeCategories))
                    put("afterCategories", JSONArray(record.afterCategories))
                    put("multiLevelEnabled", record.multiLevelEnabled)
                    put("correctedAt", record.correctedAt)
                })
            }
        }
        preferences.edit().putString(RECORDS_KEY, array.toString()).apply()
    }

    private fun JSONArray?.strings(): List<String> = if (this == null) emptyList() else buildList {
        for (index in 0 until length()) optString(index).takeIf(String::isNotBlank)?.let(::add)
    }

    private companion object {
        const val PREFERENCES = "tag_correction_journal"
        const val RECORDS_KEY = "records_v1"
        const val MAX_RECORDS = 300
    }
}

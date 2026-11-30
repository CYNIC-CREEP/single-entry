package icu.freefeng.singleentry.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupData(
    val entries: List<LedgerEntry>,
    val places: List<Place>,
    val preferences: AppPreferences
)

object DataTransferManager {
    fun writeBackup(
        context: Context,
        entries: List<LedgerEntry>,
        places: List<Place>,
        preferences: AppPreferences
    ): String {
        val timestamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val fileName = "single-entry-backup-$timestamp.json"
        val bytes = createJson(entries, places, preferences).toString(2).toByteArray(Charsets.UTF_8)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/json")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/single entry")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("无法在 Download 中创建备份")
            try {
                resolver.openOutputStream(uri, "w")?.use { it.write(bytes) }
                    ?: error("无法写入备份文件")
                resolver.update(uri, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
            } catch (error: Throwable) {
                resolver.delete(uri, null, null)
                throw error
            }
            "Download/single entry/$fileName"
        } else {
            @Suppress("DEPRECATION")
            val directory = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "single entry"
            )
            if (!directory.exists() && !directory.mkdirs()) error("无法创建 Download/single entry")
            File(directory, fileName).apply { outputStream().use { it.write(bytes) } }.absolutePath
        }
    }

    fun readBackup(context: Context, uri: Uri): BackupData {
        val text = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { reader ->
            reader.readText().also { if (it.length > 10_000_000) error("备份文件过大") }
        } ?: error("无法读取选择的文件")
        val root = JSONObject(text)
        if (root.optInt("formatVersion", 0) !in 1..1) error("不支持的备份版本")
        val places = root.getJSONArray("places").toObjectList { json ->
            Place(
                id = json.getLong("id"),
                name = json.getString("name"),
                kind = PlaceKind.from(json.getString("kind")),
                createdAt = json.getLong("createdAt"),
                aliases = json.optJSONArray("aliases").toStringList()
            )
        }
        val entries = root.getJSONArray("entries").toObjectList { json ->
            LedgerEntry(
                id = json.getLong("id"),
                title = json.getString("title"),
                amountCents = json.getLong("amountCents"),
                type = EntryType.from(json.getString("type")),
                category = canonicalMultiExpenseCategory(json.optString("category", "other")),
                incomeSource = if (json.isNull("incomeSource")) null else json.optString("incomeSource").takeIf { it.isNotBlank() },
                placeId = if (json.isNull("placeId")) null else json.getLong("placeId"),
                placeName = if (json.isNull("placeName")) null else json.getString("placeName"),
                note = json.optString("note", ""),
                timestamp = json.getLong("timestamp"),
                singleLevelCategory = json.optString("singleLevelCategory").takeIf { it.isNotBlank() },
                multiLevelCategory = json.optString("multiLevelCategory")
                    .takeIf { it.isNotBlank() }
                    ?.let(::canonicalMultiExpenseCategory),
                multiLevelCategories = json.optJSONArray("multiLevelCategories").toStringList()
                    .map(::canonicalMultiExpenseCategory)
                    .distinct(),
                routeOrigin = json.optString("routeOrigin").takeIf { it.isNotBlank() && it != "null" },
                routeDestination = json.optString("routeDestination").takeIf { it.isNotBlank() && it != "null" }
            )
        }
        val settings = root.optJSONObject("preferences") ?: JSONObject()
        val sizeSchemaVersion = settings.optInt("continuousSizeSchemaVersion", 1)
        return BackupData(
            entries = entries,
            places = places,
            preferences = AppPreferences(
                monthlyBudget = settings.optDouble("monthlyBudget", 3000.0),
                monthlyIncomeTarget = settings.optDouble("monthlyIncomeTarget", 0.0),
                monthlyBudgetByMonth = settings.optJSONObject("monthlyBudgetByMonth").toDoubleMap(),
                monthlyIncomeTargetByMonth =
                    settings.optJSONObject("monthlyIncomeTargetByMonth").toDoubleMap(),
                financeSources = settings.optJSONArray("financeSources")?.let { array ->
                    buildSet { for (index in 0 until array.length()) add(array.getString(index)) }
                }.orEmpty(),
                themePalette = settings.optInt("themePalette", 0),
                nightMode = settings.optBoolean("nightMode", false),
                followSystemNightMode = settings.optBoolean("followSystemNightMode", false),
                layoutSize = decodeSizePercent(
                    settings.opt("layoutSize").takeUnless { it == null || it == JSONObject.NULL } as? Number,
                    sizeSchemaVersion
                ),
                fontSize = decodeSizePercent(
                    settings.opt("fontSize").takeUnless { it == null || it == JSONObject.NULL } as? Number,
                    sizeSchemaVersion
                ),
                fontStyle = settings.optInt("fontStyle", 0),
                analysisTransitionStyle = settings.optInt("analysisTransitionStyle", 0).coerceIn(0, 1),
                hapticsEnabled = settings.optBoolean("hapticsEnabled", true),
                expandPlaceByDefault = settings.optBoolean("expandPlaceByDefault", false),
                showIncomeInSummary = settings.optBoolean("showIncomeInSummary", true),
                showRecentFrequent = settings.optBoolean("showRecentFrequent", true),
                recent30DaysAnalysisEnabled = settings.optBoolean("recent30DaysAnalysisEnabled", false),
                autoClipboardRecognition = settings.optBoolean("autoClipboardRecognition", true),
                showSpecificTime = settings.optBoolean("showSpecificTime", false),
                customEntryTimeEnabled = settings.optBoolean("customEntryTimeEnabled", false),
                jumpToDailyLedger = settings.optBoolean("jumpToDailyLedger", false),
                mergeSimilarExpenseKeywords = settings.optBoolean("mergeSimilarExpenseKeywords", false),
                mergeSimilarStatistics = settings.optBoolean("mergeSimilarStatistics", false),
                mergeExcludedEntryIds = settings.optJSONArray("mergeExcludedEntryIds")?.let { array ->
                    buildSet {
                        for (index in 0 until array.length()) {
                            array.optLong(index).takeIf { it != 0L }?.let(::add)
                        }
                    }
                }.orEmpty(),
                hideEntryMarkers = settings.optBoolean("hideEntryMarkers", false),
                expenseCategoryOrder = settings.optJSONArray("expenseCategoryOrder").toStringList(),
                incomeSourceOrder = settings.optJSONArray("incomeSourceOrder").toStringList(),
                hiddenExpenseCategories = settings.optJSONArray("hiddenExpenseCategories").toStringList().toSet(),
                hiddenIncomeSources = settings.optJSONArray("hiddenIncomeSources").toStringList().toSet(),
                markerStyle = settings.optInt("markerStyle", 1).coerceIn(0, 1),
                multiLevelExpenseEnabled = settings.optBoolean("multiLevelExpenseEnabled", false),
                multiTagSelectionEnabled = settings.optBoolean("multiTagSelectionEnabled", false),
                multiExpenseGroupOrder = settings.optJSONArray("multiExpenseGroupOrder").toStringList(),
                hiddenMultiExpenseGroups = settings.optJSONArray("hiddenMultiExpenseGroups").toStringList().toSet(),
                multiExpenseItemOrder = settings.optJSONObject("multiExpenseItemOrder").toStringListMap()
                    .mapValues { (_, ids) -> ids.map(::canonicalMultiExpenseCategory).distinct() },
                hiddenMultiExpenseItems = settings.optJSONArray("hiddenMultiExpenseItems").toStringList()
                    .map(::canonicalMultiExpenseCategory).toSet(),
                autoCheckUpdates = settings.optBoolean("autoCheckUpdates", true),
                dailyReminderEnabled = settings.optBoolean("dailyReminderEnabled", false),
                dailyReminderHour = settings.optInt("dailyReminderHour", 21).coerceIn(0, 23),
                dailyReminderMinute = settings.optInt("dailyReminderMinute", 0).coerceIn(0, 59),
                profileName = settings.optString("profileName", "小橘账主").ifBlank { "小橘账主" },
                profileAvatar = settings.optInt("profileAvatar", 0),
                profileImageUri = settings.optString("profileImageUri", "")
            )
        )
    }

    private fun createJson(
        entries: List<LedgerEntry>,
        places: List<Place>,
        preferences: AppPreferences
    ) = JSONObject().apply {
        put("formatVersion", 1)
        put("app", "single entry")
        put("exportedAt", System.currentTimeMillis())
        put("places", JSONArray().apply {
            places.forEach { place -> put(JSONObject().apply {
                put("id", place.id)
                put("name", place.name)
                put("kind", place.kind.value)
                put("createdAt", place.createdAt)
                put("aliases", JSONArray(place.aliases))
            }) }
        })
        put("entries", JSONArray().apply {
            entries.forEach { entry -> put(JSONObject().apply {
                put("id", entry.id)
                put("title", entry.title)
                put("amountCents", entry.amountCents)
                put("type", entry.type.value)
                put("category", entry.category)
                put("incomeSource", entry.incomeSource ?: JSONObject.NULL)
                put("placeId", entry.placeId ?: JSONObject.NULL)
                put("placeName", entry.placeName ?: JSONObject.NULL)
                put("note", entry.note)
                put("timestamp", entry.timestamp)
                put("singleLevelCategory", entry.singleLevelCategory ?: JSONObject.NULL)
                put("multiLevelCategory", entry.multiLevelCategory ?: JSONObject.NULL)
                put("multiLevelCategories", JSONArray(entry.multiLevelCategories))
                put("routeOrigin", entry.routeOrigin ?: JSONObject.NULL)
                put("routeDestination", entry.routeDestination ?: JSONObject.NULL)
            }) }
        })
        put("preferences", JSONObject().apply {
            put("monthlyBudget", preferences.monthlyBudget)
            put("monthlyIncomeTarget", preferences.monthlyIncomeTarget)
            put("monthlyBudgetByMonth", preferences.monthlyBudgetByMonth.toJsonObject())
            put("monthlyIncomeTargetByMonth", preferences.monthlyIncomeTargetByMonth.toJsonObject())
            put("financeSources", JSONArray(preferences.financeSources.toList()))
            put("themePalette", preferences.themePalette)
            put("nightMode", preferences.nightMode)
            put("followSystemNightMode", preferences.followSystemNightMode)
            put("layoutSize", preferences.layoutSize)
            put("fontSize", preferences.fontSize)
            put("continuousSizeSchemaVersion", CONTINUOUS_SIZE_SCHEMA_VERSION)
            put("fontStyle", preferences.fontStyle)
            put("analysisTransitionStyle", preferences.analysisTransitionStyle.coerceIn(0, 1))
            put("hapticsEnabled", preferences.hapticsEnabled)
            put("expandPlaceByDefault", preferences.expandPlaceByDefault)
            put("showIncomeInSummary", preferences.showIncomeInSummary)
            put("showRecentFrequent", preferences.showRecentFrequent)
            put("recent30DaysAnalysisEnabled", preferences.recent30DaysAnalysisEnabled)
            put("autoClipboardRecognition", preferences.autoClipboardRecognition)
            put("showSpecificTime", preferences.showSpecificTime)
            put("customEntryTimeEnabled", preferences.customEntryTimeEnabled)
            put("jumpToDailyLedger", preferences.jumpToDailyLedger)
            put("mergeSimilarExpenseKeywords", preferences.mergeSimilarExpenseKeywords)
            put("mergeSimilarStatistics", preferences.mergeSimilarStatistics)
            put("mergeExcludedEntryIds", JSONArray(preferences.mergeExcludedEntryIds.toList()))
            put("hideEntryMarkers", preferences.hideEntryMarkers)
            put("expenseCategoryOrder", JSONArray(preferences.expenseCategoryOrder))
            put("incomeSourceOrder", JSONArray(preferences.incomeSourceOrder))
            put("hiddenExpenseCategories", JSONArray(preferences.hiddenExpenseCategories.toList()))
            put("hiddenIncomeSources", JSONArray(preferences.hiddenIncomeSources.toList()))
            put("markerStyle", preferences.markerStyle.coerceIn(0, 1))
            put("multiLevelExpenseEnabled", preferences.multiLevelExpenseEnabled)
            put("multiTagSelectionEnabled", preferences.multiTagSelectionEnabled)
            put("multiExpenseGroupOrder", JSONArray(preferences.multiExpenseGroupOrder))
            put("hiddenMultiExpenseGroups", JSONArray(preferences.hiddenMultiExpenseGroups.toList()))
            put("multiExpenseItemOrder", preferences.multiExpenseItemOrder.toStringListJsonObject())
            put("hiddenMultiExpenseItems", JSONArray(preferences.hiddenMultiExpenseItems.toList()))
            put("autoCheckUpdates", preferences.autoCheckUpdates)
            put("dailyReminderEnabled", preferences.dailyReminderEnabled)
            put("dailyReminderHour", preferences.dailyReminderHour)
            put("dailyReminderMinute", preferences.dailyReminderMinute)
            put("profileName", preferences.profileName)
            put("profileAvatar", preferences.profileAvatar)
            put("profileImageUri", preferences.profileImageUri)
        })
    }

    private inline fun <T> JSONArray.toObjectList(transform: (JSONObject) -> T): List<T> =
        buildList {
            for (index in 0 until length()) add(transform(getJSONObject(index)))
        }

    private fun JSONObject?.toDoubleMap(): Map<String, Double> {
        if (this == null) return emptyMap()
        return buildMap {
            keys().forEach { key ->
                val value = optDouble(key, Double.NaN)
                if (value.isFinite()) put(key, value.coerceAtLeast(0.0))
            }
        }
    }

    private fun Map<String, Double>.toJsonObject(): JSONObject =
        JSONObject().apply {
            this@toJsonObject.forEach { (key, value) ->
                if (value.isFinite()) put(key, value.coerceAtLeast(0.0))
            }
        }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (index in 0 until length()) {
                optString(index).trim().takeIf(String::isNotEmpty)?.let(::add)
            }
        }.distinct()
    }

    private fun JSONObject?.toStringListMap(): Map<String, List<String>> {
        if (this == null) return emptyMap()
        return buildMap {
            keys().forEach { key ->
                optJSONArray(key).toStringList().takeIf(List<String>::isNotEmpty)?.let { put(key, it) }
            }
        }
    }

    private fun Map<String, List<String>>.toStringListJsonObject(): JSONObject =
        JSONObject().apply {
            this@toStringListJsonObject.forEach { (key, value) -> put(key, JSONArray(value)) }
        }
}

package icu.freefeng.singleentry.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.core.database.sqlite.transaction

class LedgerDatabase(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE places (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                kind TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                aliases TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE ledger_entries (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                amount_cents INTEGER NOT NULL,
                entry_type TEXT NOT NULL,
                category TEXT NOT NULL,
                income_source TEXT,
                place_id INTEGER,
                place_name TEXT,
                note TEXT NOT NULL DEFAULT '',
                entry_time INTEGER NOT NULL,
                single_level_category TEXT,
                multi_level_category TEXT,
                multi_level_categories TEXT NOT NULL DEFAULT '',
                route_origin TEXT,
                route_destination TEXT
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX entry_time_index ON ledger_entries(entry_time DESC)")
        createRecycleBinTable(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) db.execSQL("ALTER TABLE ledger_entries ADD COLUMN income_source TEXT")
        if (oldVersion < 3) createRecycleBinTable(db)
        if (oldVersion < 4) db.execSQL("ALTER TABLE places ADD COLUMN aliases TEXT NOT NULL DEFAULT ''")
        if (oldVersion < 5) {
            db.execSQL("ALTER TABLE ledger_entries ADD COLUMN single_level_category TEXT")
            db.execSQL("ALTER TABLE ledger_entries ADD COLUMN multi_level_category TEXT")
            if (oldVersion >= 3) {
                db.execSQL("ALTER TABLE recycle_bin ADD COLUMN single_level_category TEXT")
                db.execSQL("ALTER TABLE recycle_bin ADD COLUMN multi_level_category TEXT")
            }
        }
        if (oldVersion < 6) {
            db.execSQL("ALTER TABLE ledger_entries ADD COLUMN multi_level_categories TEXT NOT NULL DEFAULT ''")
            if (oldVersion >= 3) db.execSQL("ALTER TABLE recycle_bin ADD COLUMN multi_level_categories TEXT NOT NULL DEFAULT ''")
        }
        if (oldVersion < 7) {
            db.execSQL("ALTER TABLE ledger_entries ADD COLUMN route_origin TEXT")
            db.execSQL("ALTER TABLE ledger_entries ADD COLUMN route_destination TEXT")
            if (oldVersion >= 3) {
                db.execSQL("ALTER TABLE recycle_bin ADD COLUMN route_origin TEXT")
                db.execSQL("ALTER TABLE recycle_bin ADD COLUMN route_destination TEXT")
            }
        }
    }

    fun allEntries(): List<LedgerEntry> {
        val result = mutableListOf<LedgerEntry>()
        readableDatabase.query(
            "ledger_entries",
            null,
            null,
            null,
            null,
            null,
            "entry_time DESC, id DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += LedgerEntry(
                    id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                    title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
                    amountCents = cursor.getLong(cursor.getColumnIndexOrThrow("amount_cents")),
                    type = EntryType.from(cursor.getString(cursor.getColumnIndexOrThrow("entry_type"))),
                    category = cursor.getString(cursor.getColumnIndexOrThrow("category")),
                    incomeSource = cursor.getColumnIndexOrThrow("income_source").let { if (cursor.isNull(it)) null else cursor.getString(it) },
                    placeId = cursor.getColumnIndexOrThrow("place_id").let { if (cursor.isNull(it)) null else cursor.getLong(it) },
                    placeName = cursor.getColumnIndexOrThrow("place_name").let { if (cursor.isNull(it)) null else cursor.getString(it) },
                    note = cursor.getString(cursor.getColumnIndexOrThrow("note")),
                    timestamp = cursor.getLong(cursor.getColumnIndexOrThrow("entry_time")),
                    singleLevelCategory = cursor.nullableString("single_level_category"),
                    multiLevelCategory = cursor.nullableString("multi_level_category"),
                    multiLevelCategories = decodeMultiCategories(cursor.nullableString("multi_level_categories")),
                    routeOrigin = cursor.nullableString("route_origin"),
                    routeDestination = cursor.nullableString("route_destination")
                ).withCurrentBookSubscriptionCategory()
            }
        }
        return result
    }

    fun allPlaces(): List<Place> {
        val result = mutableListOf<Place>()
        readableDatabase.query("places", null, null, null, null, null, "kind ASC, name COLLATE NOCASE ASC").use { cursor ->
            while (cursor.moveToNext()) {
                result += Place(
                    id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                    name = cursor.getString(cursor.getColumnIndexOrThrow("name")),
                    kind = PlaceKind.from(cursor.getString(cursor.getColumnIndexOrThrow("kind"))),
                    createdAt = cursor.getLong(cursor.getColumnIndexOrThrow("created_at")),
                    aliases = decodePlaceAliases(cursor.getString(cursor.getColumnIndexOrThrow("aliases")))
                )
            }
        }
        return result
    }

    fun saveEntry(entry: LedgerEntry): Long {
        val values = ContentValues().apply {
            put("title", entry.title.trim())
            put("amount_cents", entry.amountCents)
            put("entry_type", entry.type.value)
            put("category", entry.category)
            if (entry.incomeSource.isNullOrBlank()) putNull("income_source") else put("income_source", entry.incomeSource)
            if (entry.placeId == null) putNull("place_id") else put("place_id", entry.placeId)
            if (entry.placeName.isNullOrBlank()) putNull("place_name") else put("place_name", entry.placeName)
            put("note", entry.note.trim())
            put("entry_time", entry.timestamp)
            if (entry.singleLevelCategory.isNullOrBlank()) putNull("single_level_category") else put("single_level_category", entry.singleLevelCategory)
            if (entry.multiLevelCategory.isNullOrBlank()) putNull("multi_level_category") else put("multi_level_category", entry.multiLevelCategory)
            put("multi_level_categories", encodeMultiCategories(entry.multiLevelCategories))
            if (entry.routeOrigin.isNullOrBlank()) putNull("route_origin") else put("route_origin", entry.routeOrigin.trim())
            if (entry.routeDestination.isNullOrBlank()) putNull("route_destination") else put("route_destination", entry.routeDestination.trim())
        }
        return if (entry.id == 0L) {
            writableDatabase.insertOrThrow("ledger_entries", null, values)
        } else {
            writableDatabase.update("ledger_entries", values, "id = ?", arrayOf(entry.id.toString()))
            entry.id
        }
    }

    fun deleteEntry(id: Long) {
        deleteEntries(setOf(id))
    }

    fun deleteEntries(ids: Set<Long>) {
        if (ids.isEmpty()) return
        val entries = allEntries().filter { it.id in ids }
        if (entries.isEmpty()) return
        val deletedAt = System.currentTimeMillis()
        writableDatabase.transaction {
            entries.forEach { entry ->
                insertOrThrow("recycle_bin", null, ContentValues().apply {
                    put("original_entry_id", entry.id)
                    put("title", entry.title)
                    put("amount_cents", entry.amountCents)
                    put("entry_type", entry.type.value)
                    put("category", entry.category)
                    if (entry.incomeSource.isNullOrBlank()) putNull("income_source") else put("income_source", entry.incomeSource)
                    if (entry.placeId == null) putNull("place_id") else put("place_id", entry.placeId)
                    if (entry.placeName.isNullOrBlank()) putNull("place_name") else put("place_name", entry.placeName)
                    put("note", entry.note)
                    put("entry_time", entry.timestamp)
                    if (entry.singleLevelCategory.isNullOrBlank()) putNull("single_level_category") else put("single_level_category", entry.singleLevelCategory)
                    if (entry.multiLevelCategory.isNullOrBlank()) putNull("multi_level_category") else put("multi_level_category", entry.multiLevelCategory)
                    put("multi_level_categories", encodeMultiCategories(entry.multiLevelCategories))
                    if (entry.routeOrigin.isNullOrBlank()) putNull("route_origin") else put("route_origin", entry.routeOrigin.trim())
                    if (entry.routeDestination.isNullOrBlank()) putNull("route_destination") else put("route_destination", entry.routeDestination.trim())
                    put("deleted_at", deletedAt)
                })
            }
            ids.chunked(500).forEach { chunk ->
                val placeholders = chunk.joinToString(",") { "?" }
                delete("ledger_entries", "id IN ($placeholders)", chunk.map(Long::toString).toTypedArray())
            }
        }
    }

    fun allRecycleBinEntries(now: Long = System.currentTimeMillis()): List<RecycleBinEntry> {
        purgeExpiredRecycleBin(now)
        val result = mutableListOf<RecycleBinEntry>()
        readableDatabase.query("recycle_bin", null, null, null, null, null, "deleted_at DESC, recycle_id DESC").use { cursor ->
            while (cursor.moveToNext()) {
                result += RecycleBinEntry(
                    recycleId = cursor.getLong(cursor.getColumnIndexOrThrow("recycle_id")),
                    deletedAt = cursor.getLong(cursor.getColumnIndexOrThrow("deleted_at")),
                    entry = LedgerEntry(
                        id = cursor.getLong(cursor.getColumnIndexOrThrow("original_entry_id")),
                        title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
                        amountCents = cursor.getLong(cursor.getColumnIndexOrThrow("amount_cents")),
                        type = EntryType.from(cursor.getString(cursor.getColumnIndexOrThrow("entry_type"))),
                        category = cursor.getString(cursor.getColumnIndexOrThrow("category")),
                        incomeSource = cursor.getColumnIndexOrThrow("income_source").let { if (cursor.isNull(it)) null else cursor.getString(it) },
                        placeId = cursor.getColumnIndexOrThrow("place_id").let { if (cursor.isNull(it)) null else cursor.getLong(it) },
                        placeName = cursor.getColumnIndexOrThrow("place_name").let { if (cursor.isNull(it)) null else cursor.getString(it) },
                        note = cursor.getString(cursor.getColumnIndexOrThrow("note")),
                        timestamp = cursor.getLong(cursor.getColumnIndexOrThrow("entry_time")),
                        singleLevelCategory = cursor.nullableString("single_level_category"),
                        multiLevelCategory = cursor.nullableString("multi_level_category"),
                        multiLevelCategories = decodeMultiCategories(cursor.nullableString("multi_level_categories")),
                        routeOrigin = cursor.nullableString("route_origin"),
                        routeDestination = cursor.nullableString("route_destination")
                    ).withCurrentBookSubscriptionCategory()
                )
            }
        }
        return result
    }

    fun restoreRecycleBinEntry(recycleId: Long): Boolean {
        val item = allRecycleBinEntries().firstOrNull { it.recycleId == recycleId } ?: return false
        writableDatabase.transaction {
            insertOrThrow("ledger_entries", null, ContentValues().apply {
                put("title", item.entry.title)
                put("amount_cents", item.entry.amountCents)
                put("entry_type", item.entry.type.value)
                put("category", item.entry.category)
                if (item.entry.incomeSource.isNullOrBlank()) putNull("income_source") else put("income_source", item.entry.incomeSource)
                if (item.entry.placeId == null) putNull("place_id") else put("place_id", item.entry.placeId)
                if (item.entry.placeName.isNullOrBlank()) putNull("place_name") else put("place_name", item.entry.placeName)
                put("note", item.entry.note)
                put("entry_time", item.entry.timestamp)
                if (item.entry.singleLevelCategory.isNullOrBlank()) putNull("single_level_category") else put("single_level_category", item.entry.singleLevelCategory)
                if (item.entry.multiLevelCategory.isNullOrBlank()) putNull("multi_level_category") else put("multi_level_category", item.entry.multiLevelCategory)
                put("multi_level_categories", encodeMultiCategories(item.entry.multiLevelCategories))
                if (item.entry.routeOrigin.isNullOrBlank()) putNull("route_origin") else put("route_origin", item.entry.routeOrigin.trim())
                if (item.entry.routeDestination.isNullOrBlank()) putNull("route_destination") else put("route_destination", item.entry.routeDestination.trim())
            })
            delete("recycle_bin", "recycle_id = ?", arrayOf(recycleId.toString()))
        }
        return true
    }

    fun discardRecycleCopies(originalEntryIds: Set<Long>) {
        if (originalEntryIds.isEmpty()) return
        writableDatabase.transaction {
            originalEntryIds.chunked(500).forEach { chunk ->
                val placeholders = chunk.joinToString(",") { "?" }
                delete("recycle_bin", "original_entry_id IN ($placeholders)", chunk.map(Long::toString).toTypedArray())
            }
        }
    }

    fun clearRecycleBin() {
        writableDatabase.delete("recycle_bin", null, null)
    }

    fun purgeExpiredRecycleBin(now: Long = System.currentTimeMillis()) {
        writableDatabase.delete("recycle_bin", "deleted_at < ?", arrayOf((now - RECYCLE_RETENTION_MILLIS).toString()))
    }

    fun savePlace(place: Place): Long {
        val values = ContentValues().apply {
            put("name", place.name.trim())
            put("kind", place.kind.value)
            put("created_at", place.createdAt)
            put("aliases", encodePlaceAliases(place.aliases))
        }
        return if (place.id == 0L) {
            writableDatabase.insertOrThrow("places", null, values)
        } else {
            writableDatabase.update("places", values, "id = ?", arrayOf(place.id.toString()))
            writableDatabase.execSQL(
                "UPDATE ledger_entries SET place_name = ? WHERE place_id = ?",
                arrayOf<Any>(place.name.trim(), place.id)
            )
            place.id
        }
    }

    fun deletePlace(id: Long) {
        writableDatabase.delete("places", "id = ?", arrayOf(id.toString()))
    }

    fun migratePlaceKind(names: List<String>, from: PlaceKind, to: PlaceKind) {
        if (names.isEmpty()) return
        writableDatabase.transaction {
            names.chunked(400).forEach { chunk ->
                val placeholders = chunk.joinToString(",") { "?" }
                val arguments = arrayOf(to.value, from.value, *chunk.toTypedArray())
                execSQL(
                    "UPDATE places SET kind = ? WHERE kind = ? AND name COLLATE NOCASE IN ($placeholders)",
                    arguments
                )
            }
        }
    }

    fun migrateLegacyEntryCategories() {
        allEntries().asSequence()
            .filter { it.type == EntryType.EXPENSE && it.category in setOf("food", "daily", "fun") }
            .forEach { entry ->
                val detected = EntryClassifier.classifyExpense("${entry.title} ${entry.note}")
                val migrated = when (entry.category) {
                    "food" -> if (detected == "drink") "drink" else "meal"
                    "daily" -> if (detected == "skincare") "skincare" else "daily"
                    "fun" -> if (detected == "travel") "travel" else "fun"
                    else -> entry.category
                }
                if (migrated != entry.category) saveEntry(entry.copy(category = migrated))
            }
    }

    /**
     * Re-runs the current high-confidence classifier for a one-time app migration.
     * The caller records a migration version so later manual choices stay intact.
     */
    fun reclassifyRecognizedExpenseCategories(): Int {
        val updates = allEntries().mapNotNull { entry ->
            if (entry.type != EntryType.EXPENSE) return@mapNotNull null
            val detected = EntryClassifier.classifyExpense("${entry.title} ${entry.note}")
            detected.takeIf { it != "other" && it != entry.category }?.let { entry.id to it }
        }
        if (updates.isEmpty()) return 0
        writableDatabase.transaction {
            updates.forEach { (id, category) ->
                update(
                    "ledger_entries",
                    ContentValues().apply { put("category", category) },
                    "id = ?",
                    arrayOf(id.toString())
                )
            }
        }
        return updates.size
    }

    fun clearEntries() {
        writableDatabase.delete("ledger_entries", null, null)
    }

    fun replaceAll(entries: List<LedgerEntry>, places: List<Place>) {
        val database = writableDatabase
        database.transaction {
            delete("ledger_entries", null, null)
            delete("places", null, null)
            delete("recycle_bin", null, null)
            places.forEach { place ->
                insertOrThrow("places", null, ContentValues().apply {
                    put("id", place.id)
                    put("name", place.name)
                    put("kind", place.kind.value)
                    put("created_at", place.createdAt)
                    put("aliases", encodePlaceAliases(place.aliases))
                })
            }
            entries.forEach { entry ->
                insertOrThrow("ledger_entries", null, ContentValues().apply {
                    put("id", entry.id)
                    put("title", entry.title)
                    put("amount_cents", entry.amountCents)
                    put("entry_type", entry.type.value)
                    put("category", entry.category)
                    if (entry.incomeSource.isNullOrBlank()) putNull("income_source") else put("income_source", entry.incomeSource)
                    if (entry.placeId == null) putNull("place_id") else put("place_id", entry.placeId)
                    if (entry.placeName.isNullOrBlank()) putNull("place_name") else put("place_name", entry.placeName)
                    put("note", entry.note)
                    put("entry_time", entry.timestamp)
                    if (entry.singleLevelCategory.isNullOrBlank()) putNull("single_level_category") else put("single_level_category", entry.singleLevelCategory)
                    if (entry.multiLevelCategory.isNullOrBlank()) putNull("multi_level_category") else put("multi_level_category", entry.multiLevelCategory)
                    put("multi_level_categories", encodeMultiCategories(entry.multiLevelCategories))
                    if (entry.routeOrigin.isNullOrBlank()) putNull("route_origin") else put("route_origin", entry.routeOrigin.trim())
                    if (entry.routeDestination.isNullOrBlank()) putNull("route_destination") else put("route_destination", entry.routeDestination.trim())
                })
            }
        }
    }

    /** Switches the active category namespace without losing either choice. */
    fun switchExpenseCategoryMode(enableMultiLevel: Boolean): Int {
        val updates = allEntries().mapNotNull { entry ->
            if (entry.type != EntryType.EXPENSE) return@mapNotNull null
            val text = "${entry.title} ${entry.note}"
            if (enableMultiLevel) {
                val single = entry.singleLevelCategory
                    ?: entry.category.takeUnless(::isMultiExpenseCategory)
                    ?: EntryClassifier.classifyExpense(text)
                val multi = entry.multiLevelCategory?.takeIf(::isMultiExpenseCategory)
                    ?: classifyMultiExpense(text)
                    ?: singleCategoryToMultiExpense(single)
                val categories = entry.multiLevelCategories
                    .filter(::isMultiExpenseCategory)
                    .takeIf { multi in it }
                    ?: listOf(multi)
                entry.copy(
                    category = multi,
                    singleLevelCategory = single,
                    multiLevelCategory = multi,
                    multiLevelCategories = categories
                )
            } else {
                val multi = entry.multiLevelCategory
                    ?: entry.category.takeIf(::isMultiExpenseCategory)
                val single = entry.singleLevelCategory?.takeUnless(::isMultiExpenseCategory)
                    ?: EntryClassifier.classifyExpense(text)
                entry.copy(category = single, singleLevelCategory = single, multiLevelCategory = multi)
            }.takeIf { switched -> switched != entry }
        }
        if (updates.isEmpty()) return 0
        writableDatabase.transaction { updates.forEach(::saveEntry) }
        return updates.size
    }

    companion object {
        private const val DB_NAME = "single_entry.db"
        private const val DB_VERSION = 7
        private const val RECYCLE_RETENTION_MILLIS = 24L * 60L * 60L * 1000L

        private fun createRecycleBinTable(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS recycle_bin (
                    recycle_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    original_entry_id INTEGER NOT NULL,
                    title TEXT NOT NULL,
                    amount_cents INTEGER NOT NULL,
                    entry_type TEXT NOT NULL,
                    category TEXT NOT NULL,
                    income_source TEXT,
                    place_id INTEGER,
                    place_name TEXT,
                    note TEXT NOT NULL DEFAULT '',
                    entry_time INTEGER NOT NULL,
                    single_level_category TEXT,
                    multi_level_category TEXT,
                    multi_level_categories TEXT NOT NULL DEFAULT '',
                    route_origin TEXT,
                    route_destination TEXT,
                    deleted_at INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS recycle_deleted_at_index ON recycle_bin(deleted_at DESC)")
        }
    }
}

private fun android.database.Cursor.nullableString(column: String): String? =
    getColumnIndexOrThrow(column).let { index -> if (isNull(index)) null else getString(index) }

private const val PLACE_ALIAS_SEPARATOR = "\u001F"

private fun encodePlaceAliases(aliases: List<String>): String = aliases.asSequence()
    .map(String::trim)
    .filter(String::isNotEmpty)
    .distinctBy(String::lowercase)
    .joinToString(PLACE_ALIAS_SEPARATOR)

private fun decodePlaceAliases(raw: String?): List<String> = raw.orEmpty()
    .split(PLACE_ALIAS_SEPARATOR)
    .map(String::trim)
    .filter(String::isNotEmpty)
    .distinctBy(String::lowercase)

private const val MULTI_CATEGORY_SEPARATOR = "\u001E"

private fun encodeMultiCategories(values: List<String>): String = values.asSequence()
    .map(String::trim)
    .filter(::isMultiExpenseCategory)
    .distinct()
    .joinToString(MULTI_CATEGORY_SEPARATOR)

private fun decodeMultiCategories(raw: String?): List<String> = raw.orEmpty()
    .split(MULTI_CATEGORY_SEPARATOR)
    .map(String::trim)
    .filter(::isMultiExpenseCategory)
    .distinct()

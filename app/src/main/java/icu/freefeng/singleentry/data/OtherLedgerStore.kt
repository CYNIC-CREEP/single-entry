package icu.freefeng.singleentry.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.core.database.sqlite.transaction

/**
 * A completely separate notebook used for temporary / delegated bookkeeping.
 *
 * OT data deliberately lives in its own database file.  Nothing in
 * [LedgerDatabase], exports, budgets, or analysis can see these rows, which
 * makes the isolation a data-layer guarantee rather than a UI convention.
 */
class OtherLedgerStore(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE ot_books (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE ot_entries (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                book_id INTEGER NOT NULL,
                title TEXT NOT NULL,
                amount_cents INTEGER NOT NULL,
                entry_type TEXT NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL,
                FOREIGN KEY(book_id) REFERENCES ot_books(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX ot_entry_book_time ON ot_entries(book_id, created_at DESC, id DESC)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun books(): List<OtherLedgerBook> {
        val books = mutableListOf<OtherLedgerBook>()
        readableDatabase.query(
            "ot_books",
            null,
            null,
            null,
            null,
            null,
            "created_at ASC, id ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                books += OtherLedgerBook(
                    id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                    title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
                    note = cursor.getString(cursor.getColumnIndexOrThrow("note")),
                    createdAt = cursor.getLong(cursor.getColumnIndexOrThrow("created_at")),
                    updatedAt = cursor.getLong(cursor.getColumnIndexOrThrow("updated_at"))
                )
            }
        }
        return books
    }

    fun entries(bookId: Long): List<OtherLedgerEntry> {
        val entries = mutableListOf<OtherLedgerEntry>()
        readableDatabase.query(
            "ot_entries",
            null,
            "book_id = ?",
            arrayOf(bookId.toString()),
            null,
            null,
            "created_at DESC, id DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                entries += OtherLedgerEntry(
                    id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                    bookId = cursor.getLong(cursor.getColumnIndexOrThrow("book_id")),
                    title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
                    amountCents = cursor.getLong(cursor.getColumnIndexOrThrow("amount_cents")),
                    type = OtherLedgerEntryType.from(cursor.getString(cursor.getColumnIndexOrThrow("entry_type"))),
                    note = cursor.getString(cursor.getColumnIndexOrThrow("note")),
                    createdAt = cursor.getLong(cursor.getColumnIndexOrThrow("created_at"))
                )
            }
        }
        return entries
    }

    fun entriesByBook(): Map<Long, List<OtherLedgerEntry>> =
        books().associate { it.id to entries(it.id) }

    /**
     * Renames only the legacy generated OT titles. User-edited names are left
     * untouched, so this is safe to run on every launch.
     */
    fun migrateDefaultBookTitles() {
        val legacyTitle = Regex("""(?i)^OT(?:\s*(\d+))?$""")
        val legacyBooks = books().mapNotNull { book ->
            val match = legacyTitle.matchEntire(book.title.trim()) ?: return@mapNotNull null
            val number = match.groupValues.getOrNull(1)?.toIntOrNull() ?: 1
            book.id to "账单$number"
        }
        if (legacyBooks.isEmpty()) return

        writableDatabase.transaction {
            legacyBooks.forEach { (bookId, title) ->
                update(
                    "ot_books",
                    ContentValues().apply {
                        put("title", title)
                        put("updated_at", System.currentTimeMillis())
                    },
                    "id = ?",
                    arrayOf(bookId.toString())
                )
            }
        }
    }

    fun createBook(title: String, note: String = ""): Long {
        val now = System.currentTimeMillis()
        return writableDatabase.insertOrThrow(
            "ot_books",
            null,
            ContentValues().apply {
                put("title", title.trim().ifBlank { "账单1" })
                put("note", note.trim())
                put("created_at", now)
                put("updated_at", now)
            }
        )
    }

    fun saveBook(book: OtherLedgerBook) {
        writableDatabase.update(
            "ot_books",
            ContentValues().apply {
                put("title", book.title.trim().ifBlank { "账单1" })
                put("note", book.note.trim())
                put("updated_at", System.currentTimeMillis())
            },
            "id = ?",
            arrayOf(book.id.toString())
        )
    }

    fun saveEntry(entry: OtherLedgerEntry): Long {
        val values = ContentValues().apply {
            put("book_id", entry.bookId)
            put("title", entry.title.trim())
            put("amount_cents", if (entry.type == OtherLedgerEntryType.NOTE) 0 else entry.amountCents)
            put("entry_type", entry.type.value)
            put("note", entry.note.trim())
            put("created_at", entry.createdAt)
        }
        val id = if (entry.id == 0L) {
            writableDatabase.insertOrThrow("ot_entries", null, values)
        } else {
            writableDatabase.update(
                "ot_entries",
                values,
                "id = ? AND book_id = ?",
                arrayOf(entry.id.toString(), entry.bookId.toString())
            )
            entry.id
        }
        writableDatabase.update(
            "ot_books",
            ContentValues().apply { put("updated_at", System.currentTimeMillis()) },
            "id = ?",
            arrayOf(entry.bookId.toString())
        )
        return id
    }

    fun deleteEntry(entryId: Long) {
        writableDatabase.delete("ot_entries", "id = ?", arrayOf(entryId.toString()))
    }

    /** Deletes the page and every row on it in one transaction. */
    fun deleteBook(bookId: Long) {
        writableDatabase.transaction {
            delete("ot_entries", "book_id = ?", arrayOf(bookId.toString()))
            delete("ot_books", "id = ?", arrayOf(bookId.toString()))
        }
    }

    companion object {
        private const val DATABASE_NAME = "single_entry_ot.db"
        private const val DATABASE_VERSION = 1
    }
}

data class OtherLedgerBook(
    val id: Long = 0,
    val title: String = "账单1",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

enum class OtherLedgerEntryType(val value: String) {
    EXPENSE("expense"),
    INCOME("income"),
    NOTE("note");

    companion object {
        fun from(value: String): OtherLedgerEntryType =
            entries.firstOrNull { it.value == value } ?: EXPENSE
    }
}

data class OtherLedgerEntry(
    val id: Long = 0,
    val bookId: Long,
    val title: String,
    val amountCents: Long = 0,
    val type: OtherLedgerEntryType = OtherLedgerEntryType.EXPENSE,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

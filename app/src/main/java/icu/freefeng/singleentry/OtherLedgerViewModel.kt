package icu.freefeng.singleentry

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import icu.freefeng.singleentry.data.OtherLedgerBook
import icu.freefeng.singleentry.data.OtherLedgerEntry
import icu.freefeng.singleentry.data.OtherLedgerStore

/**
 * State holder for the isolated OT notebook.
 *
 * This ViewModel never references [LedgerViewModel], making it impossible for
 * an OT entry to leak into the main ledger's totals or analysis.
 */
class OtherLedgerViewModel(application: Application) : AndroidViewModel(application) {
    private val store = OtherLedgerStore(application)

    var books by mutableStateOf<List<OtherLedgerBook>>(emptyList())
        private set

    var entriesByBook by mutableStateOf<Map<Long, List<OtherLedgerEntry>>>(emptyMap())
        private set

    var selectedBookId by mutableStateOf<Long?>(null)
        private set

    init {
        store.migrateDefaultBookTitles()
        refresh()
        if (books.isEmpty()) {
            selectedBookId = store.createBook("账单1")
            refresh()
        }
        if (selectedBookId == null) selectedBookId = books.firstOrNull()?.id
    }

    fun selectBook(bookId: Long) {
        if (books.any { it.id == bookId }) selectedBookId = bookId
    }

    fun createBook(): Long {
        val id = store.createBook("账单${nextDefaultBookNumber()}")
        selectedBookId = id
        refresh()
        return id
    }

    fun updateBook(bookId: Long, title: String, note: String) {
        val book = books.firstOrNull { it.id == bookId } ?: return
        store.saveBook(book.copy(title = title.trim().ifBlank { book.title }, note = note.trim()))
        refresh()
    }

    fun saveEntry(entry: OtherLedgerEntry): Long {
        if (books.none { it.id == entry.bookId }) return 0L
        val id = store.saveEntry(entry)
        refresh()
        return id
    }

    fun deleteEntry(entryId: Long) {
        store.deleteEntry(entryId)
        refresh()
    }

    fun deleteBook(bookId: Long) {
        val oldIndex = books.indexOfFirst { it.id == bookId }.coerceAtLeast(0)
        store.deleteBook(bookId)
        refresh()
        if (books.isEmpty()) {
            selectedBookId = store.createBook("账单1")
            refresh()
        } else {
            selectedBookId = books[oldIndex.coerceAtMost(books.lastIndex)].id
        }
    }

    private fun nextDefaultBookNumber(): Int {
        val generatedTitle = Regex("""^账单(\d+)$""")
        return books
            .mapNotNull { generatedTitle.matchEntire(it.title.trim())?.groupValues?.get(1)?.toIntOrNull() }
            .maxOrNull()
            ?.plus(1)
            ?: 1
    }

    private fun refresh() {
        books = store.books()
        entriesByBook = books.associate { it.id to store.entries(it.id) }
        if (selectedBookId !in books.map { it.id }.toSet()) {
            selectedBookId = books.firstOrNull()?.id
        }
    }

    override fun onCleared() {
        store.close()
        super.onCleared()
    }
}

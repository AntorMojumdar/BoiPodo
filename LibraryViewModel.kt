package com.antor.boipodo.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.antor.boipodo.data.BookEntity
import com.antor.boipodo.data.BookRepository
import com.antor.boipodo.data.BookStatus
import com.antor.boipodo.data.ImportResult
import com.antor.boipodo.download.BookDownloader
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SortMode(val label: String) {
    ADDED("সম্প্রতি যোগ করা"),
    OPENED("সম্প্রতি খোলা"),
    TITLE("বর্ণানুক্রমে"),
    PROGRESS("পড়ার অগ্রগতি"),
}

enum class StatusFilter(val label: String) {
    ALL("সব"),
    READING("পড়ছি"),
    COMPLETED("শেষ"),
}

class LibraryViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = BookRepository(app)
    private val prefs = app.getSharedPreferences("settings", Context.MODE_PRIVATE)

    val query = MutableStateFlow("")
    val sort = MutableStateFlow(
        runCatching { SortMode.valueOf(prefs.getString("sort", null) ?: "") }.getOrDefault(SortMode.ADDED)
    )
    val grid = MutableStateFlow(prefs.getBoolean("grid", true))
    val filter = MutableStateFlow(StatusFilter.ALL)
    val importProgress = MutableStateFlow<Pair<Int, Int>?>(null)
    val messages = MutableSharedFlow<String>(extraBufferCapacity = 8)

    private val allBooks: StateFlow<List<BookEntity>> =
        repo.books.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val all: StateFlow<List<BookEntity>> get() = allBooks

    /** "সম্প্রতি পড়া" — সর্বশেষ খোলা ৮টি বই */
    val recent: StateFlow<List<BookEntity>> =
        allBooks.map { list -> list.filter { it.lastOpenedAt > 0 }.sortedByDescending { it.lastOpenedAt }.take(8) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val totalBytes: StateFlow<Long> =
        allBooks.map { repo.totalStorageBytes(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    private fun comparatorFor(s: SortMode): Comparator<BookEntity> = when (s) {
        SortMode.ADDED -> compareByDescending { it.addedAt }
        SortMode.OPENED -> compareByDescending { it.lastOpenedAt }
        SortMode.TITLE -> compareBy { it.title.lowercase() }
        SortMode.PROGRESS -> compareByDescending { it.progressPercent }
    }

    val books: StateFlow<List<BookEntity>> =
        combine(allBooks, query, sort, filter) { list, q, s, f ->
            list.asSequence()
                .filter { b ->
                    q.isBlank() || b.title.contains(q, true) ||
                        b.author.contains(q, true) || b.fileName.contains(q, true)
                }
                .filter { b ->
                    when (f) {
                        StatusFilter.ALL -> true
                        StatusFilter.READING -> b.status == BookStatus.READING
                        StatusFilter.COMPLETED -> b.status == BookStatus.COMPLETED
                    }
                }
                .sortedWith(comparatorFor(s))
                .toList()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setSort(mode: SortMode) {
        sort.value = mode
        prefs.edit().putString("sort", mode.name).apply()
    }

    fun toggleGrid() {
        grid.value = !grid.value
        prefs.edit().putBoolean("grid", grid.value).apply()
    }

    fun import(uris: List<Uri>) {
        viewModelScope.launch {
            var added = 0
            val problems = mutableListOf<String>()
            importProgress.value = 0 to uris.size
            uris.forEachIndexed { i, uri ->
                when (val r = repo.import(uri)) {
                    is ImportResult.Added -> added++
                    is ImportResult.Duplicate -> problems += tr("“{0}” আগে থেকেই আছে", r.title)
                    is ImportResult.Failed -> problems += "${r.name}: ${r.reason}"
                }
                importProgress.value = (i + 1) to uris.size
            }
            importProgress.value = null
            val parts = buildList {
                if (added > 0) add(tr("{0} টি বই যোগ হয়েছে", added))
                addAll(problems)
            }
            messages.emit(parts.joinToString("\n"))
        }
    }

    fun edit(book: BookEntity, title: String, author: String) {
        viewModelScope.launch { repo.edit(book, title, author) }
    }

    fun remove(book: BookEntity) {
        viewModelScope.launch {
            repo.remove(book)
            BookDownloader.get(getApplication()).onBookRemoved(book.id)
            messages.emit(tr("“{0}” সরানো হয়েছে", book.title))
        }
    }
}

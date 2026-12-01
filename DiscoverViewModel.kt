package com.antor.boipodo.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.antor.boipodo.discover.DiscoverBook
import com.antor.boipodo.discover.DiscoverRepository
import com.antor.boipodo.discover.FormatFilter
import com.antor.boipodo.discover.FormatType
import com.antor.boipodo.discover.LangFilter
import com.antor.boipodo.discover.Net
import com.antor.boipodo.discover.ResolveOutcome
import com.antor.boipodo.discover.SearchFilters
import com.antor.boipodo.discover.SearchHistoryStore
import com.antor.boipodo.download.BookDownloader
import com.antor.boipodo.download.EnqueueResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

data class DetailsUi(val book: DiscoverBook, val resolving: Boolean, val error: String? = null)

class DiscoverViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = DiscoverRepository(app)
    private val history = SearchHistoryStore(app)
    val downloader = BookDownloader.get(app)

    val query = MutableStateFlow("")
    val filters = MutableStateFlow(SearchFilters())
    val results = MutableStateFlow<List<DiscoverBook>>(emptyList())
    val loading = MutableStateFlow(false)
    val loadingMore = MutableStateFlow(false)
    val searched = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)
    val warnings = MutableStateFlow<List<String>>(emptyList())
    val canLoadMore = MutableStateFlow(false)
    val historyList = MutableStateFlow(history.recent())
    val popular = MutableStateFlow(history.popular())
    val details = MutableStateFlow<DetailsUi?>(null)
    val messages = MutableSharedFlow<String>(extraBufferCapacity = 8)

    private var page = 1
    private var searchJob: Job? = null
    private var resolveJob: Job? = null

    private fun offlineMsg() = tr("ইন্টারনেট সংযোগ নেই। সংযোগ চালু করে আবার চেষ্টা করুন।")

    fun searchFor(q: String) { query.value = q; search() }

    fun search() {
        val q = query.value.trim()
        if (q.isEmpty()) return
        searchJob?.cancel()
        page = 1
        loading.value = true
        error.value = null
        warnings.value = emptyList()
        searched.value = true
        results.value = emptyList()
        canLoadMore.value = false
        searchJob = viewModelScope.launch {
            try {
                val r = repo.search(q, filters.value, 1)
                results.value = r.books
                warnings.value = r.warnings
                canLoadMore.value = r.hasMore
                history.add(q)
                refreshHistory()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error.value = if (!Net.isOnline(getApplication())) offlineMsg()
                else tr("উৎসগুলো থেকে ফল আনা যায়নি। একটু পরে আবার চেষ্টা করুন।")
            } finally {
                loading.value = false
            }
        }
    }

    fun loadMore() {
        if (loadingMore.value || loading.value) return
        val q = query.value.trim()
        loadingMore.value = true
        viewModelScope.launch {
            try {
                val r = repo.search(q, filters.value, page + 1)
                page += 1
                val have = results.value.map { it.key }.toSet()
                results.value = results.value + r.books.filter { it.key !in have }
                canLoadMore.value = r.hasMore && r.books.isNotEmpty()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                messages.emit(tr("আরও ফল আনা যায়নি"))
            } finally {
                loadingMore.value = false
            }
        }
    }

    fun clearQuery() {
        searchJob?.cancel()
        query.value = ""
        results.value = emptyList()
        searched.value = false
        error.value = null
        loading.value = false
        canLoadMore.value = false
    }

    fun setLang(l: LangFilter) { filters.value = filters.value.copy(lang = l); if (searched.value) search() }
    fun setFormat(f: FormatFilter) { filters.value = filters.value.copy(format = f); if (searched.value) search() }
    fun setAuthor(a: String) { filters.value = filters.value.copy(author = a) }
    fun resetFilters() { filters.value = SearchFilters(); if (searched.value) search() }

    private fun refreshHistory() {
        historyList.value = history.recent()
        popular.value = history.popular()
    }

    fun removeHistory(q: String) { history.remove(q); refreshHistory() }
    fun clearHistory() { history.clear(); refreshHistory() }

    // ---------- বিস্তারিত ----------

    fun openDetails(book: DiscoverBook) {
        details.value = DetailsUi(book, resolving = book.files.isEmpty())
        if (book.files.isEmpty()) resolveDetails(book)
    }

    fun retryDetails() { details.value?.book?.let { details.value = DetailsUi(it, true); resolveDetails(it) } }

    private fun resolveDetails(book: DiscoverBook) {
        resolveJob?.cancel()
        resolveJob = viewModelScope.launch {
            try {
                when (val r = repo.resolve(book)) {
                    is ResolveOutcome.Ready -> {
                        details.value = DetailsUi(r.book, false)
                        results.value = results.value.map { if (it.key == r.book.key) r.book else it }
                    }
                    is ResolveOutcome.Unavailable -> details.value = DetailsUi(book, false, r.reason)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                details.value = DetailsUi(book, false, if (!Net.isOnline(getApplication())) offlineMsg() else tr("ফাইলের তথ্য আনা যায়নি"))
            }
        }
    }

    fun closeDetails() { resolveJob?.cancel(); details.value = null }

    // ---------- ডাউনলোড ----------

    /** [type] null হলে PDF-কে অগ্রাধিকার, না থাকলে EPUB */
    fun download(book: DiscoverBook, type: FormatType?) {
        viewModelScope.launch {
            if (!Net.isOnline(getApplication())) { messages.emit(offlineMsg()); return@launch }
            val ready = if (book.files.isNotEmpty()) book else {
                try {
                    when (val r = repo.resolve(book)) {
                        is ResolveOutcome.Ready -> r.book
                        is ResolveOutcome.Unavailable -> { messages.emit(r.reason); return@launch }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    messages.emit(tr("ফাইলের তথ্য আনা যায়নি, আবার চেষ্টা করুন")); return@launch
                }
            }
            val file = (if (type != null) ready.files.firstOrNull { it.type == type }
            else ready.files.firstOrNull { it.type == FormatType.PDF } ?: ready.files.firstOrNull())
            if (file == null) { messages.emit(tr("এই ফরম্যাটে ফাইল পাওয়া যায়নি")); return@launch }
            when (val r = downloader.enqueue(ready, file)) {
                is EnqueueResult.Added -> messages.emit(tr("“{0}” ডাউনলোড কিউতে যোগ হয়েছে", ready.title))
                is EnqueueResult.Resumed -> messages.emit(tr("ডাউনলোড আবার শুরু হয়েছে"))
                is EnqueueResult.AlreadyQueued -> messages.emit(tr("এটি আগে থেকেই ডাউনলোড হচ্ছে বা কিউতে আছে"))
                is EnqueueResult.AlreadyDownloaded -> messages.emit(tr("এই বইটি আগেই ডাউনলোড করা আছে"))
                is EnqueueResult.Rejected -> messages.emit(r.reason)
            }
        }
    }
}

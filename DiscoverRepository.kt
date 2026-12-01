package com.antor.boipodo.discover

import com.antor.boipodo.ui.tr
import android.content.Context
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.io.IOException

class DiscoverRepository(private val ctx: Context) {
    private val ia = IaSource()
    private val sources: List<BookSource> = listOf(ia, OpenLibrarySource(), GutendexSource())

    companion object {
        private val ISBN = Regex("^(\\d{9}[\\dXx]|\\d{13})$")

        fun detectIsbn(q: String): String? {
            val d = q.replace("-", "").replace(" ", "")
            return if (ISBN.matches(d)) d.uppercase() else null
        }
    }

    suspend fun search(rawQuery: String, filters: SearchFilters, page: Int): SearchPage {
        val query = rawQuery.trim()
        if (query.isBlank()) return SearchPage(emptyList(), emptyList(), false)
        if (!Net.isOnline(ctx)) throw IOException("offline")
        val isbn = detectIsbn(query)

        val outcomes = coroutineScope {
            sources.map { s ->
                async { s to runCatching { s.search(query, isbn, filters, page) } }
            }.map { it.await() }
        }
        val warnings = ArrayList<String>()
        val lists = ArrayList<List<DiscoverBook>>()
        var anyOk = false
        var hasMore = false
        for ((s, r) in outcomes) {
            val books = r.getOrNull()
            if (books == null) {
                warnings.add(s.name)
            } else {
                anyOk = true
                if (books.size >= s.pageSize - 2) hasMore = true
                lists.add(books)
            }
        }
        if (!anyOk) throw IOException("all sources failed")

        // সূত্রগুলো পালা করে মেলানো, একই বই (একই key) একবার
        val seen = LinkedHashMap<String, DiscoverBook>()
        val maxLen = lists.maxOfOrNull { it.size } ?: 0
        for (i in 0 until maxLen) {
            for (l in lists) {
                val b = l.getOrNull(i) ?: continue
                val old = seen[b.key]
                if (old == null) seen[b.key] = b
                else if (old.description.isBlank() && b.description.isNotBlank()) seen[b.key] = old.copy(description = b.description)
            }
        }
        var books = seen.values.toList()
        filters.format.type?.let { t -> books = books.filter { t in it.formatHints } }
        return SearchPage(books, warnings, hasMore)
    }

    /** বিস্তারিত খোলার/ডাউনলোডের আগে সত্যিকারের ফাইল-লিংক নিশ্চিত করে */
    suspend fun resolve(book: DiscoverBook): ResolveOutcome {
        if (book.files.isNotEmpty()) return ResolveOutcome.Ready(book)
        if (!Net.isOnline(ctx)) throw IOException("offline")
        return if (book.key.startsWith("ia:")) ia.resolve(book)
        else ResolveOutcome.Unavailable(tr("এই উৎসের ফাইল পাওয়া যায়নি"))
    }
}

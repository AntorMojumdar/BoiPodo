package com.antor.boipodo.discover

import com.antor.boipodo.ui.tr
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

internal fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

/** স্ট্রিং বা অ্যারে — যেটাই আসুক প্রথম মান */
internal fun JSONObject.text(name: String): String {
    val v = opt(name) ?: return ""
    if (v === JSONObject.NULL) return ""
    if (v is JSONArray) return if (v.length() > 0) v.optString(0, "").trim() else ""
    return v.toString().trim()
}

internal fun JSONObject.strings(name: String): List<String> {
    val v = opt(name) ?: return emptyList()
    if (v === JSONObject.NULL) return emptyList()
    if (v is JSONArray) {
        val list = ArrayList<String>()
        for (i in 0 until v.length()) {
            val s = v.optString(i, "").trim()
            if (s.isNotEmpty()) list.add(s)
        }
        return list
    }
    val s = v.toString().trim()
    return if (s.isEmpty()) emptyList() else listOf(s)
}

internal fun cleanHtml(raw: String, max: Int = 700): String {
    val s = raw.replace(Regex("<[^>]*>"), " ")
        .replace("&nbsp;", " ").replace("&amp;", "&").replace("&quot;", "\"")
        .replace("&lt;", "<").replace("&gt;", ">").replace("&#39;", "'")
        .replace(Regex("\\s+"), " ").trim()
    return if (s.length > max) s.take(max).trimEnd() + "…" else s
}

/** Lucene-এর বিশেষ চিহ্ন বাদ দেয় */
internal fun sanitizeQuery(q: String): String =
    q.replace(Regex("[+\\-!(){}\\[\\]^\"~*?:\\\\/&|]"), " ").replace(Regex("\\s+"), " ").trim()

interface BookSource {
    val name: String
    val pageSize: Int
    suspend fun search(query: String, isbn: String?, f: SearchFilters, page: Int): List<DiscoverBook>
}

/** Internet Archive — শুধু সীমাবদ্ধ-নয় (ধার-নির্ভর নয়) টেক্সট আইটেম */
class IaSource : BookSource {
    override val name = "Internet Archive"
    override val pageSize = 20

    override suspend fun search(query: String, isbn: String?, f: SearchFilters, page: Int): List<DiscoverBook> {
        val clauses = ArrayList<String>()
        if (isbn != null) {
            clauses.add("isbn:($isbn)")
        } else {
            val q = sanitizeQuery(query)
            if (q.isBlank()) return emptyList()
            clauses.add("(title:($q)^3 OR creator:($q)^2 OR ($q))")
        }
        val author = sanitizeQuery(f.author)
        if (author.isNotBlank()) clauses.add("creator:($author)")
        if (f.lang != LangFilter.ALL) {
            clauses.add("(" + f.lang.iaNames.joinToString(" OR ") { "language:$it" } + ")")
        }
        clauses.add(
            when (f.format) {
                FormatFilter.ALL -> "(format:(PDF) OR format:(EPUB))"
                FormatFilter.PDF -> "format:(PDF)"
                FormatFilter.EPUB -> "format:(EPUB)"
            }
        )
        clauses.add("mediatype:texts")
        clauses.add("NOT access-restricted-item:true")
        clauses.add("NOT collection:(inlibrary OR printdisabled)")
        val q = clauses.joinToString(" AND ")

        val fields = listOf("identifier", "title", "creator", "description", "language", "year", "format")
            .joinToString("") { "&fl%5B%5D=$it" }
        val url = "https://archive.org/advancedsearch.php?q=${enc(q)}$fields&rows=$pageSize&page=$page&output=json"
        val docs = JSONObject(Net.getText(url)).optJSONObject("response")?.optJSONArray("docs") ?: return emptyList()

        val out = ArrayList<DiscoverBook>()
        for (i in 0 until docs.length()) {
            val d = docs.optJSONObject(i) ?: continue
            val id = d.text("identifier")
            if (id.isBlank()) continue
            val formats = d.strings("format")
            val hints = LinkedHashSet<FormatType>()
            if (formats.any { it.contains("pdf", true) }) hints.add(FormatType.PDF)
            if (formats.any { it.equals("EPUB", true) }) hints.add(FormatType.EPUB)
            if (hints.isEmpty()) continue
            out.add(
                DiscoverBook(
                    key = "ia:$id",
                    title = d.text("title").ifBlank { id },
                    authors = d.strings("creator").joinToString(", "),
                    description = cleanHtml(d.strings("description").joinToString(" ")),
                    language = langLabel(d.text("language")),
                    year = d.text("year"),
                    coverUrl = "https://archive.org/services/img/${enc(id)}",
                    sourceName = name,
                    sourceUrl = "https://archive.org/details/${enc(id)}",
                    formatHints = hints,
                )
            )
        }
        return out
    }

    /** আইটেমের Metadata থেকে সত্যিকারের ডাউনলোড-লিংক বের করে */
    suspend fun resolve(book: DiscoverBook): ResolveOutcome {
        val id = book.key.removePrefix("ia:")
        val json = JSONObject(Net.getText("https://archive.org/metadata/${enc(id)}"))
        val meta = json.optJSONObject("metadata") ?: return ResolveOutcome.Unavailable(tr("উৎসে বইটির তথ্য পাওয়া যায়নি"))
        if (meta.text("access-restricted-item").equals("true", true) || json.optBoolean("is_dark", false)) {
            return ResolveOutcome.Unavailable(tr("এই বইটি এখন ডাউনলোডের জন্য উন্মুক্ত নয়"))
        }
        val files = json.optJSONArray("files") ?: return ResolveOutcome.Unavailable(tr("কোনো ফাইল পাওয়া যায়নি"))

        var pdf: BookFile? = null
        var pdfRank = Int.MAX_VALUE
        var epub: BookFile? = null
        for (i in 0 until files.length()) {
            val f = files.optJSONObject(i) ?: continue
            if (f.text("private").equals("true", true)) continue
            val fname = f.text("name")
            if (fname.isBlank()) continue
            val lower = fname.lowercase()
            val size = f.text("size").toLongOrNull() ?: 0L
            val md5 = f.text("md5").ifBlank { null }
            val url = "https://archive.org/download/${enc(id)}/" +
                fname.split("/").joinToString("/") { enc(it).replace("+", "%20") }
            if (lower.endsWith(".pdf")) {
                val fmt = f.text("format")
                val rank = when {
                    fmt.equals("Text PDF", true) -> 0
                    fmt.equals("Image Container PDF", true) -> 1
                    else -> 2
                }
                if (rank < pdfRank) {
                    pdfRank = rank
                    pdf = BookFile(FormatType.PDF, url, size, md5, fname)
                }
            } else if (lower.endsWith(".epub") && epub == null) {
                epub = BookFile(FormatType.EPUB, url, size, md5, fname)
            }
        }
        val list = listOfNotNull(pdf, epub)
        if (list.isEmpty()) return ResolveOutcome.Unavailable(tr("PDF বা EPUB ফাইল পাওয়া যায়নি"))
        return ResolveOutcome.Ready(
            book.copy(
                files = list,
                formatHints = list.map { it.type }.toSet(),
                description = book.description.ifBlank { cleanHtml(meta.strings("description").joinToString(" ")) },
                authors = book.authors.ifBlank { meta.strings("creator").joinToString(", ") },
            )
        )
    }
}

/** Open Library — শুধু Internet Archive-এ পূর্ণ পাবলিক স্ক্যান আছে এমন বই; ISBN খোঁজার জন্য */
class OpenLibrarySource : BookSource {
    override val name = "Open Library"
    override val pageSize = 20

    override suspend fun search(query: String, isbn: String?, f: SearchFilters, page: Int): List<DiscoverBook> {
        if (f.format == FormatFilter.EPUB) return emptyList()
        val base = if (isbn != null) "isbn=$isbn" else {
            if (query.isBlank()) return emptyList()
            "q=${enc(query)}"
        }
        var url = "https://openlibrary.org/search.json?$base&has_fulltext=true&limit=$pageSize&page=$page&fields=key,title,author_name,cover_i,ia,public_scan_b,language,first_publish_year"
        if (f.author.isNotBlank()) url += "&author=${enc(f.author)}"
        if (f.lang != LangFilter.ALL) url += "&language=${f.lang.iso3}"
        val docs = JSONObject(Net.getText(url)).optJSONArray("docs") ?: return emptyList()

        val out = ArrayList<DiscoverBook>()
        for (i in 0 until docs.length()) {
            val d = docs.optJSONObject(i) ?: continue
            if (!d.optBoolean("public_scan_b", false)) continue
            val ia = d.strings("ia").firstOrNull() ?: continue
            val cover = d.optLong("cover_i", 0L)
            out.add(
                DiscoverBook(
                    key = "ia:$ia",
                    title = d.text("title").ifBlank { ia },
                    authors = d.strings("author_name").take(3).joinToString(", "),
                    description = "",
                    language = langLabel(d.text("language")),
                    year = d.text("first_publish_year"),
                    coverUrl = if (cover > 0) "https://covers.openlibrary.org/b/id/$cover-M.jpg"
                    else "https://archive.org/services/img/${enc(ia)}",
                    sourceName = "Open Library · Internet Archive",
                    sourceUrl = "https://archive.org/details/${enc(ia)}",
                    formatHints = setOf(FormatType.PDF),
                )
            )
        }
        return out
    }
}

/** Project Gutenberg (Gutendex API) — শুধু পাবলিক ডোমেইন (copyright=false) */
class GutendexSource : BookSource {
    override val name = "Project Gutenberg"
    override val pageSize = 20

    private fun flipName(n: String): String {
        val i = n.indexOf(", ")
        return if (i > 0) n.substring(i + 2) + " " + n.substring(0, i) else n
    }

    override suspend fun search(query: String, isbn: String?, f: SearchFilters, page: Int): List<DiscoverBook> {
        if (isbn != null) return emptyList()
        val q = listOf(query, f.author).filter { it.isNotBlank() }.joinToString(" ")
        if (q.isBlank()) return emptyList()
        var url = "https://gutendex.com/books/?search=${enc(q)}&copyright=false&page=$page"
        if (f.lang != LangFilter.ALL) url += "&languages=${f.lang.iso1}"
        val text = try {
            Net.getText(url)
        } catch (e: HttpException) {
            if (e.code == 404) return emptyList() else throw e
        }
        val results = JSONObject(text).optJSONArray("results") ?: return emptyList()

        val out = ArrayList<DiscoverBook>()
        for (i in 0 until results.length()) {
            val b = results.optJSONObject(i) ?: continue
            val id = b.optInt("id", 0)
            if (id <= 0) continue
            val formats = b.optJSONObject("formats") ?: continue
            val files = ArrayList<BookFile>()
            var cover: String? = null
            val keys = formats.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = formats.optString(k, "")
                if (v.isBlank()) continue
                when {
                    k.startsWith("application/epub+zip") && files.none { it.type == FormatType.EPUB } ->
                        files.add(BookFile(FormatType.EPUB, v, 0L, null, "pg$id.epub"))
                    k.startsWith("application/pdf") && files.none { it.type == FormatType.PDF } ->
                        files.add(BookFile(FormatType.PDF, v, 0L, null, "pg$id.pdf"))
                    k.startsWith("image/jpeg") -> cover = v
                }
            }
            if (files.isEmpty()) continue
            if (f.format.type != null && files.none { it.type == f.format.type }) continue
            val authors = b.optJSONArray("authors")
            val names = ArrayList<String>()
            if (authors != null) {
                for (j in 0 until authors.length()) {
                    val n = authors.optJSONObject(j)?.optString("name", "").orEmpty()
                    if (n.isNotBlank()) names.add(flipName(n))
                }
            }
            val summary = b.strings("summaries").firstOrNull().orEmpty()
                .replace("(This is an automatically generated summary.)", "")
            out.add(
                DiscoverBook(
                    key = "pg:$id",
                    title = b.optString("title", "").ifBlank { "Project Gutenberg #$id" },
                    authors = names.joinToString(", "),
                    description = cleanHtml(summary),
                    language = b.strings("languages").joinToString(" · ") { langLabel(it) },
                    year = "",
                    coverUrl = cover,
                    sourceName = name,
                    sourceUrl = "https://www.gutenberg.org/ebooks/$id",
                    formatHints = files.map { it.type }.toSet(),
                    files = files,
                )
            )
        }
        return out
    }
}

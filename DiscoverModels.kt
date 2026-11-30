package com.antor.boipodo.discover

/** ডাউনলোডযোগ্য ফাইলের ধরন */
enum class FormatType(val label: String, val ext: String, val mime: String) {
    PDF("PDF", "pdf", "application/pdf"),
    EPUB("EPUB", "epub", "application/epub+zip"),
}

enum class FormatFilter(val label: String, val type: FormatType?) {
    ALL("সব ফরম্যাট", null),
    PDF("PDF", FormatType.PDF),
    EPUB("EPUB", FormatType.EPUB),
}

enum class LangFilter(val label: String, val iso1: String, val iso3: String, val iaNames: List<String>) {
    ALL("সব ভাষা", "", "", emptyList()),
    BENGALI("বাংলা", "bn", "ben", listOf("Bengali", "ben", "bn")),
    ENGLISH("English", "en", "eng", listOf("English", "eng", "en")),
    HINDI("हिन्दी", "hi", "hin", listOf("Hindi", "hin", "hi")),
    ARABIC("العربية", "ar", "ara", listOf("Arabic", "ara", "ar")),
    SANSKRIT("संस्कृत", "sa", "san", listOf("Sanskrit", "san", "sa")),
}

data class SearchFilters(
    val lang: LangFilter = LangFilter.ALL,
    val format: FormatFilter = FormatFilter.ALL,
    val author: String = "",
) {
    val activeCount: Int
        get() = (if (lang != LangFilter.ALL) 1 else 0) +
            (if (format != FormatFilter.ALL) 1 else 0) +
            (if (author.isNotBlank()) 1 else 0)
}

/** একটি ডাউনলোডযোগ্য ফাইল (উৎসের নির্দিষ্ট লিংকসহ) */
data class BookFile(
    val type: FormatType,
    val url: String,
    val size: Long,      // বাইট; অজানা হলে 0
    val md5: String?,    // উৎস দিলে অখণ্ডতা যাচাইয়ে ব্যবহৃত হয়
    val name: String,
)

data class DiscoverBook(
    val key: String,                 // "ia:<id>" অথবা "pg:<id>" — ডুপ্লিকেট শনাক্তের জন্য
    val title: String,
    val authors: String,
    val description: String,
    val language: String,
    val year: String,
    val coverUrl: String?,
    val sourceName: String,
    val sourceUrl: String,
    val formatHints: Set<FormatType>,
    val files: List<BookFile> = emptyList(), // Internet Archive-এর ক্ষেত্রে বিস্তারিত খোলার সময় পূরণ হয়
)

sealed interface ResolveOutcome {
    data class Ready(val book: DiscoverBook) : ResolveOutcome
    data class Unavailable(val reason: String) : ResolveOutcome
}

data class SearchPage(
    val books: List<DiscoverBook>,
    val warnings: List<String>,
    val hasMore: Boolean,
)

fun langLabel(code: String): String = when (code.trim().lowercase()) {
    "bn", "ben", "bengali" -> "বাংলা"
    "en", "eng", "english" -> "English"
    "hi", "hin", "hindi" -> "हिन्दी"
    "ar", "ara", "arabic" -> "العربية"
    "ur", "urd", "urdu" -> "اردو"
    "sa", "san", "sanskrit" -> "संस्कृत"
    "fr", "fre", "fra", "french" -> "Français"
    "de", "ger", "deu", "german" -> "Deutsch"
    "" -> ""
    else -> code.trim().uppercase()
}

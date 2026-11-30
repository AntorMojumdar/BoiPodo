package com.antor.boipodo.download

import com.antor.boipodo.discover.FormatType

enum class DlStatus { QUEUED, DOWNLOADING, PAUSED, VERIFYING, COMPLETED, FAILED }

data class DownloadItem(
    val id: String,
    val bookKey: String,
    val title: String,
    val author: String,
    val coverUrl: String?,
    val format: FormatType,
    val url: String,
    val fileName: String,
    val expectedSize: Long,
    val md5: String?,
    val sourceName: String,
    val sourceUrl: String,
    val status: DlStatus,
    val downloaded: Long = 0L,
    val total: Long = 0L,
    val error: String? = null,
    val filePath: String? = null,       // EPUB-এর চূড়ান্ত ফাইল
    val libraryBookId: Long? = null,    // PDF লাইব্রেরিতে যোগ হলে
    val createdAt: Long,
    val finishedAt: Long = 0L,
) {
    val progress: Float
        get() = if (total > 0) (downloaded.toFloat() / total).coerceIn(0f, 1f) else 0f
    val isActive: Boolean
        get() = status == DlStatus.QUEUED || status == DlStatus.DOWNLOADING || status == DlStatus.VERIFYING
}

sealed interface EnqueueResult {
    data object Added : EnqueueResult
    data object Resumed : EnqueueResult
    data object AlreadyQueued : EnqueueResult
    data class AlreadyDownloaded(val libraryBookId: Long?) : EnqueueResult
    data class Rejected(val reason: String) : EnqueueResult
}

/** [discardPart] সত্য হলে আংশিক ফাইল মুছে পরেরবার গোড়া থেকে শুরু হয় */
class DlException(message: String, val discardPart: Boolean = false) : Exception(message)

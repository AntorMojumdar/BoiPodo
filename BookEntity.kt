package com.antor.boipodo.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val author: String = "",
    val fileName: String,
    val filePath: String,
    val coverPath: String?,
    val pageCount: Int,
    val fileSize: Long,
    val sha256: String,
    val addedAt: Long,
    val lastOpenedAt: Long = 0,
    val lastPage: Int = 0, // 0-ভিত্তিক
) {
    val status: BookStatus
        get() = when {
            lastOpenedAt == 0L -> BookStatus.NOT_STARTED
            lastPage >= pageCount - 1 -> BookStatus.COMPLETED
            else -> BookStatus.READING
        }

    /** 0..100 */
    val progressPercent: Int
        get() = if (lastOpenedAt == 0L || pageCount <= 0) 0
        else (((lastPage + 1) * 100f) / pageCount).toInt().coerceIn(0, 100)
}

enum class BookStatus { NOT_STARTED, READING, COMPLETED }

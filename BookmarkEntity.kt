package com.antor.boipodo.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val page: Int, // 0-ভিত্তিক
    val title: String,
    val createdAt: Long,
)

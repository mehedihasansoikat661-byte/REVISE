package com.revise.app.data.local.entity

import androidx.room.Entity

@Entity(tableName = "book_reading_entries", primaryKeys = ["date", "bookTitle"])
data class BookReadingEntryEntity(
    val date: String,
    val bookTitle: String,
    val targetPages: Int,
    val actualPages: Int
)

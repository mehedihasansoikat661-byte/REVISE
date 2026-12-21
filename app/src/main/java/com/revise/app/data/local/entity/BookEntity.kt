package com.revise.app.data.local.entity
import androidx.room.Entity
import androidx.room.PrimaryKey
@Entity(tableName = "books")
data class BookEntity(@PrimaryKey val title: String, val author: String = "", val category: String, val currentPage: Int = 0, val totalPages: Int = 0, val completed: Boolean = false)

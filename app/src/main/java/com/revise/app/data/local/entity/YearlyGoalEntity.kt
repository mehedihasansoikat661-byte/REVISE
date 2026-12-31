package com.revise.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "yearly_goals")
data class YearlyGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val year: Int,
    val title: String,
    val description: String = "",
    val completed: Boolean = false
)

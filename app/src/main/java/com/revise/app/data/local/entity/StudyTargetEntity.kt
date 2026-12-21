package com.revise.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "study_targets")
data class StudyTargetEntity(
    @PrimaryKey
    val targetDate: String,
    val hours: Int,
    val minutes: Int
)

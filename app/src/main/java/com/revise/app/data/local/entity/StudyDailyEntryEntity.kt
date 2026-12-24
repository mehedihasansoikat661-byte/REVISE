package com.revise.app.data.local.entity

import androidx.room.Entity

@Entity(tableName = "study_daily_entries", primaryKeys = ["date", "subject"])
data class StudyDailyEntryEntity(val date: String, val subject: String, val completed: Boolean = false)

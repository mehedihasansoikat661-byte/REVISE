package com.revise.app.data.local.entity

import androidx.room.Entity

@Entity(tableName = "self_care_records", primaryKeys = ["date", "activity"])
data class SelfCareRecordEntity(
    val date: String,
    val activity: String,
    val completed: Boolean = false
)

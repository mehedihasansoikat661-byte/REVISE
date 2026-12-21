package com.revise.app.data.local.entity

import androidx.room.Entity

@Entity(
    tableName = "spiritual_records",
    primaryKeys = ["date", "activity"]
)
data class SpiritualRecordEntity(
    val date: String,
    val activity: String,
    val completed: Boolean = false
)

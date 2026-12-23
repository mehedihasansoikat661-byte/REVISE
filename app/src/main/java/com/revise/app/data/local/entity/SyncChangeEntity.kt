package com.revise.app.data.local.entity

import androidx.room.Entity

@Entity(tableName = "sync_changes", primaryKeys = ["tableName", "recordId"])
data class SyncChangeEntity(
    val tableName: String,
    val recordId: String,
    val deleted: Boolean,
    val changedAt: Long
)

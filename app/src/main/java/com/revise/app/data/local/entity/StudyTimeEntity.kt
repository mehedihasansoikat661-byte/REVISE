
package com.revise.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "study_time_records")
data class StudyTimeEntity(
    @PrimaryKey
    val date: String,

    val hours: Int,

    val minutes: Int
)

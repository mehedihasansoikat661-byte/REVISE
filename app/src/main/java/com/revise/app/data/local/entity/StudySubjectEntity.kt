package com.revise.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "study_subjects")
data class StudySubjectEntity(
    @PrimaryKey
    val subject: String,
    val completed: Boolean = false
)

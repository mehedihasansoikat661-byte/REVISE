package com.revise.app.data.local.entity

import androidx.room.Entity

@Entity(tableName = "skill_time_targets", primaryKeys = ["targetDate", "skill"])
data class SkillTimeTargetEntity(
    val targetDate: String,
    val skill: String,
    val hours: Int,
    val minutes: Int
)

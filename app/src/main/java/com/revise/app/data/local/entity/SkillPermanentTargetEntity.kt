package com.revise.app.data.local.entity

import androidx.room.Entity

@Entity(tableName = "skill_permanent_targets", primaryKeys = ["skill"])
data class SkillPermanentTargetEntity(
    val skill: String,
    val hours: Int,
    val minutes: Int
)

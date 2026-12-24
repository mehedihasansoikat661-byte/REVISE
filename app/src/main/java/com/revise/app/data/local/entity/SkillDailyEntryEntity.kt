package com.revise.app.data.local.entity

import androidx.room.Entity

@Entity(tableName = "skill_daily_entries", primaryKeys = ["date", "skill"])
data class SkillDailyEntryEntity(val date: String, val skill: String, val completed: Boolean = false)

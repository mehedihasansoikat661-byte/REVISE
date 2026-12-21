package com.revise.app.data.local.entity
import androidx.room.Entity
import androidx.room.PrimaryKey
@Entity(tableName = "skill_time_records")
data class SkillTimeEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val date: String, val skill: String, val hours: Int, val minutes: Int)

package com.revise.app.data.local.entity
import androidx.room.Entity
import androidx.room.PrimaryKey
@Entity(tableName = "skill_routines")
data class SkillRoutineEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val title: String, val completed: Boolean = false)

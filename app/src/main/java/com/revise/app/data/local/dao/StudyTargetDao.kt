package com.revise.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.revise.app.data.local.entity.StudyTargetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyTargetDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTarget(target: StudyTargetEntity)

    @Query("SELECT * FROM study_targets WHERE targetDate = :date")
    fun getTargetByDate(date: String): Flow<StudyTargetEntity?>

    @Query("SELECT * FROM study_targets ORDER BY targetDate DESC")
    fun getAllTargets(): Flow<List<StudyTargetEntity>>
}

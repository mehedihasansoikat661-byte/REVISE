package com.revise.app.data.local.dao

import androidx.room.*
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
    @Query("DELETE FROM study_targets WHERE targetDate = :date")
    suspend fun deleteTarget(date: String)
    @Query("SELECT * FROM study_targets")
    suspend fun backupRows(): List<StudyTargetEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun restoreRows(rows: List<StudyTargetEntity>)
    @Query("DELETE FROM study_targets")
    suspend fun clearRows()
}
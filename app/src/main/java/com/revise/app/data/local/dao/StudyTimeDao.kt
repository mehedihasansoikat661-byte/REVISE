package com.revise.app.data.local.dao

import androidx.room.*
import com.revise.app.data.local.entity.StudyTimeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyTimeDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveStudyTime(record: StudyTimeEntity)
    @Query("SELECT * FROM study_time_records WHERE date = :date")
    fun getStudyTimeByDate(date: String): Flow<StudyTimeEntity?>
    @Query("SELECT * FROM study_time_records ORDER BY date DESC")
    fun getAllStudyRecords(): Flow<List<StudyTimeEntity>>
    @Query("DELETE FROM study_time_records WHERE date = :date")
    suspend fun deleteStudyTime(date: String)
    @Query("SELECT * FROM study_time_records")
    suspend fun backupRows(): List<StudyTimeEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun restoreRows(rows: List<StudyTimeEntity>)
    @Query("DELETE FROM study_time_records")
    suspend fun clearRows()
}
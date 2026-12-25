package com.revise.app.data.local.dao

import androidx.room.*
import com.revise.app.data.local.entity.StudySubjectEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StudySubjectDao {
    @Query("SELECT * FROM study_daily_entries ORDER BY date DESC, subject COLLATE NOCASE")
    fun getAllDailyEntries(): Flow<List<com.revise.app.data.local.entity.StudyDailyEntryEntity>>
    @Query("SELECT * FROM study_daily_entries WHERE date = :date ORDER BY subject COLLATE NOCASE")
    fun getDailyEntries(date: String): Flow<List<com.revise.app.data.local.entity.StudyDailyEntryEntity>>
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addDailyEntry(entry: com.revise.app.data.local.entity.StudyDailyEntryEntity): Long
    @Query("UPDATE study_daily_entries SET completed = :completed WHERE date = :date AND subject = :subject")
    suspend fun setDailyCompletion(date: String, subject: String, completed: Boolean)
    @Query("UPDATE OR IGNORE study_daily_entries SET subject = :newName WHERE date = :date AND subject = :oldName")
    suspend fun renameDailyEntry(date: String, oldName: String, newName: String): Int
    @Query("DELETE FROM study_daily_entries WHERE date = :date AND subject = :subject")
    suspend fun deleteDailyEntry(date: String, subject: String)
    @Query("SELECT * FROM study_daily_entries")
    suspend fun backupDailyEntries(): List<com.revise.app.data.local.entity.StudyDailyEntryEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun restoreDailyEntries(rows: List<com.revise.app.data.local.entity.StudyDailyEntryEntity>)
    @Query("DELETE FROM study_daily_entries")
    suspend fun clearDailyEntries()

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addSubject(subject: StudySubjectEntity)
    @Query("UPDATE study_subjects SET completed = :completed WHERE subject = :subject")
    suspend fun updateCompletion(subject: String, completed: Boolean)
    suspend fun updateSubject(subject: StudySubjectEntity) { updateCompletion(subject.subject, subject.completed) }
    @Query("UPDATE OR IGNORE study_subjects SET subject = :newName WHERE subject = :oldName")
    suspend fun renameSubject(oldName: String, newName: String): Int
    @Query("DELETE FROM study_subjects WHERE subject = :subject")
    suspend fun deleteSubject(subject: String)
    @Query("SELECT * FROM study_subjects ORDER BY subject COLLATE NOCASE ASC")
    fun getAllSubjects(): Flow<List<StudySubjectEntity>>
    @Query("SELECT * FROM study_subjects")
    suspend fun backupRows(): List<StudySubjectEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun restoreRows(rows: List<StudySubjectEntity>)
    @Query("DELETE FROM study_subjects")
    suspend fun clearRows()
}
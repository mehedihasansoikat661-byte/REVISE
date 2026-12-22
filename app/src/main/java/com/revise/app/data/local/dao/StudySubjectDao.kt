package com.revise.app.data.local.dao

import androidx.room.*
import com.revise.app.data.local.entity.StudySubjectEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StudySubjectDao {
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
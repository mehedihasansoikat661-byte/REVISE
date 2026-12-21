package com.revise.app.data.local.dao
import androidx.room.*
import com.revise.app.data.local.entity.*
import kotlinx.coroutines.flow.Flow
@Dao
interface IntellectualDao {
 @Query("SELECT * FROM skills ORDER BY name COLLATE NOCASE") fun getSkills(): Flow<List<SkillEntity>>
 @Insert(onConflict=OnConflictStrategy.IGNORE) suspend fun addSkill(skill: SkillEntity)
 @Query("DELETE FROM skills WHERE name=:name") suspend fun deleteSkill(name:String)
 @Query("SELECT * FROM skill_routines ORDER BY id DESC") fun getRoutines(): Flow<List<SkillRoutineEntity>>
 @Insert suspend fun addRoutine(item:SkillRoutineEntity)
 @Query("UPDATE skill_routines SET completed=:completed WHERE id=:id") suspend fun setRoutineCompleted(id:Long,completed:Boolean)
 @Query("DELETE FROM skill_routines WHERE id=:id") suspend fun deleteRoutine(id:Long)
 @Query("SELECT * FROM skill_time_records ORDER BY date DESC,id DESC") fun getSkillTimeRecords():Flow<List<SkillTimeEntity>>
 @Insert suspend fun addSkillTime(record:SkillTimeEntity)
 @Query("SELECT * FROM books ORDER BY title COLLATE NOCASE") fun getBooks():Flow<List<BookEntity>>
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun saveBook(book:BookEntity)
 @Query("DELETE FROM books WHERE title=:title") suspend fun deleteBook(title:String)
}

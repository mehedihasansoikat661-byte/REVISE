package com.revise.app.data.local.dao
import androidx.room.*
import com.revise.app.data.local.entity.*
import kotlinx.coroutines.flow.Flow
@Dao
interface IntellectualDao {
 @Query("SELECT * FROM skills ORDER BY name COLLATE NOCASE") fun getSkills(): Flow<List<SkillEntity>>
 @Insert(onConflict=OnConflictStrategy.IGNORE) suspend fun addSkill(skill: SkillEntity)
 @Query("UPDATE skills SET name=:newName, note=:note WHERE name=:oldName") suspend fun updateSkill(oldName:String,newName:String,note:String)
 @Query("UPDATE skill_time_records SET skill=:newName WHERE skill=:oldName") suspend fun renameSkillTimeRecords(oldName:String,newName:String)
 @Query("UPDATE skill_time_targets SET skill=:newName WHERE skill=:oldName") suspend fun renameSkillTimeTargets(oldName:String,newName:String)
 @Query("UPDATE skill_permanent_targets SET skill=:newName WHERE skill=:oldName") suspend fun renamePermanentSkillTarget(oldName:String,newName:String)
 @Query("DELETE FROM skill_time_records WHERE skill=:name") suspend fun deleteSkillTimeRecords(name:String)
 @Query("DELETE FROM skill_time_targets WHERE skill=:name") suspend fun deleteSkillTimeTargets(name:String)
 @Query("DELETE FROM skills WHERE name=:name") suspend fun deleteSkill(name:String)
 @Query("SELECT * FROM skill_daily_entries ORDER BY date DESC, skill COLLATE NOCASE") fun getAllDailySkillEntries():Flow<List<SkillDailyEntryEntity>>
 @Query("SELECT * FROM skill_daily_entries WHERE date=:date ORDER BY skill COLLATE NOCASE") fun getDailySkillEntries(date:String):Flow<List<SkillDailyEntryEntity>>
 @Insert(onConflict=OnConflictStrategy.IGNORE) suspend fun addDailySkillEntry(entry:SkillDailyEntryEntity):Long
 @Query("UPDATE skill_daily_entries SET completed=:completed WHERE date=:date AND skill=:skill") suspend fun setDailySkillCompletion(date:String,skill:String,completed:Boolean)
 @Query("UPDATE OR IGNORE skill_daily_entries SET skill=:newName WHERE date=:date AND skill=:oldName") suspend fun renameDailySkillEntry(date:String,oldName:String,newName:String):Int
 @Query("DELETE FROM skill_daily_entries WHERE date=:date AND skill=:skill") suspend fun deleteDailySkillEntry(date:String,skill:String)
 @Query("SELECT * FROM skill_daily_entries") suspend fun backupDailySkillEntries():List<SkillDailyEntryEntity>
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun restoreDailySkillEntries(rows:List<SkillDailyEntryEntity>)
 @Query("DELETE FROM skill_daily_entries") suspend fun clearDailySkillEntries()
 @Query("SELECT * FROM skill_routines ORDER BY id DESC") fun getRoutines(): Flow<List<SkillRoutineEntity>>
 @Insert suspend fun addRoutine(item:SkillRoutineEntity)
 @Query("UPDATE skill_routines SET title=:title WHERE id=:id") suspend fun updateRoutine(id:Long,title:String)
 @Query("UPDATE skill_routines SET completed=:completed WHERE id=:id") suspend fun setRoutineCompleted(id:Long,completed:Boolean)
 @Query("DELETE FROM skill_routines WHERE id=:id") suspend fun deleteRoutine(id:Long)
 @Query("SELECT * FROM skill_time_records ORDER BY date DESC,id DESC") fun getSkillTimeRecords():Flow<List<SkillTimeEntity>>
 @Query("SELECT * FROM skill_time_targets ORDER BY targetDate DESC, skill COLLATE NOCASE") fun getSkillTimeTargets():Flow<List<SkillTimeTargetEntity>>
 @Query("SELECT * FROM skill_permanent_targets ORDER BY skill COLLATE NOCASE") fun getPermanentSkillTargets(): Flow<List<SkillPermanentTargetEntity>>
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun savePermanentSkillTarget(target: SkillPermanentTargetEntity)
 @Query("DELETE FROM skill_permanent_targets WHERE skill=:skill") suspend fun deletePermanentSkillTarget(skill:String)
 @Query("SELECT * FROM skill_permanent_targets") suspend fun backupPermanentSkillTargets(): List<SkillPermanentTargetEntity>
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun restorePermanentSkillTargets(rows: List<SkillPermanentTargetEntity>)
 @Query("DELETE FROM skill_permanent_targets") suspend fun clearPermanentSkillTargets()
 @Query("SELECT * FROM skill_time_targets WHERE targetDate=:date AND skill=:skill") fun getSkillTimeTarget(date:String, skill:String):Flow<SkillTimeTargetEntity?>
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun saveSkillTimeTarget(target:SkillTimeTargetEntity)
 @Query("DELETE FROM skill_time_targets WHERE targetDate=:date AND skill=:skill") suspend fun deleteSkillTimeTarget(date:String,skill:String)
 @Insert suspend fun addSkillTime(record:SkillTimeEntity)
 @Query("UPDATE skill_time_records SET date=:date, skill=:skill, hours=:hours, minutes=:minutes WHERE id=:id") suspend fun updateSkillTime(id:Long,date:String,skill:String,hours:Int,minutes:Int)
 @Query("DELETE FROM skill_time_records WHERE id=:id") suspend fun deleteSkillTime(id:Long)
 @Query("SELECT * FROM book_reading_entries ORDER BY date DESC, bookTitle COLLATE NOCASE") fun getBookReadingEntries():Flow<List<BookReadingEntryEntity>>
 @Query("SELECT * FROM book_reading_entries WHERE date=:date AND bookTitle=:bookTitle") fun getBookReadingEntry(date:String, bookTitle:String):Flow<BookReadingEntryEntity?>
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun saveBookReadingEntry(entry:BookReadingEntryEntity)
 @Query("DELETE FROM book_reading_entries WHERE date=:date AND bookTitle=:bookTitle") suspend fun deleteBookReadingEntry(date:String, bookTitle:String)
 @Query("SELECT * FROM book_reading_entries") suspend fun backupBookReadingEntries():List<BookReadingEntryEntity>
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun restoreBookReadingEntries(rows:List<BookReadingEntryEntity>)
 @Query("DELETE FROM book_reading_entries") suspend fun clearBookReadingEntries()
 @Query("SELECT * FROM books ORDER BY title COLLATE NOCASE") fun getBooks():Flow<List<BookEntity>>
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun saveBook(book:BookEntity)
 @Query("DELETE FROM books WHERE title=:title") suspend fun deleteBook(title:String)
 @Query("SELECT * FROM skills") suspend fun backupSkills(): List<SkillEntity>
 @Query("SELECT * FROM skill_routines") suspend fun backupRoutines(): List<SkillRoutineEntity>
 @Query("SELECT * FROM skill_time_records") suspend fun backupSkillTimes(): List<SkillTimeEntity>
 @Query("SELECT * FROM skill_time_targets") suspend fun backupSkillTimeTargets(): List<SkillTimeTargetEntity>
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun restoreSkillTimeTargets(rows:List<SkillTimeTargetEntity>)
 @Query("DELETE FROM skill_time_targets") suspend fun clearSkillTimeTargets()
 @Query("SELECT * FROM books") suspend fun backupBooks(): List<BookEntity>
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun restoreSkills(rows: List<SkillEntity>)
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun restoreRoutines(rows: List<SkillRoutineEntity>)
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun restoreSkillTimes(rows: List<SkillTimeEntity>)
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun restoreBooks(rows: List<BookEntity>)
 @Query("DELETE FROM skills") suspend fun clearSkills()
 @Query("DELETE FROM skill_routines") suspend fun clearRoutines()
 @Query("DELETE FROM skill_time_records") suspend fun clearSkillTimes()
 @Query("DELETE FROM books") suspend fun clearBooks()
}
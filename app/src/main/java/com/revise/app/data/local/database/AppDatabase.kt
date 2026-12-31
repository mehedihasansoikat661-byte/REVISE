package com.revise.app.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.revise.app.data.local.dao.StudySubjectDao
import com.revise.app.data.local.dao.StudyTargetDao
import com.revise.app.data.local.dao.StudyTimeDao
import com.revise.app.data.local.dao.IntellectualDao
import com.revise.app.data.local.dao.SpiritualDao
import com.revise.app.data.local.dao.SelfCareDao
import com.revise.app.data.local.dao.YearlyGoalDao
import com.revise.app.data.local.entity.StudySubjectEntity
import com.revise.app.data.local.entity.StudyTargetEntity
import com.revise.app.data.local.entity.StudyTimeEntity
import com.revise.app.data.local.entity.SkillEntity
import com.revise.app.data.local.entity.SkillRoutineEntity
import com.revise.app.data.local.entity.SkillTimeEntity
import com.revise.app.data.local.entity.BookEntity
import com.revise.app.data.local.entity.SkillTimeTargetEntity
import com.revise.app.data.local.entity.SkillPermanentTargetEntity
import com.revise.app.data.local.entity.SpiritualRecordEntity
import com.revise.app.data.local.entity.SelfCareRecordEntity
import com.revise.app.data.local.entity.StudyDailyEntryEntity
import com.revise.app.data.local.entity.SkillDailyEntryEntity
import com.revise.app.data.local.entity.YearlyGoalEntity
import com.revise.app.data.local.entity.BookReadingEntryEntity

@Database(
    entities = [StudyTimeEntity::class, StudyTargetEntity::class, StudySubjectEntity::class, SkillEntity::class, SkillRoutineEntity::class, SkillTimeEntity::class, BookEntity::class, SpiritualRecordEntity::class, SelfCareRecordEntity::class, SkillTimeTargetEntity::class, SkillPermanentTargetEntity::class, StudyDailyEntryEntity::class, SkillDailyEntryEntity::class, BookReadingEntryEntity::class, YearlyGoalEntity::class],
    version = 12,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun studyTimeDao(): StudyTimeDao
    abstract fun studyTargetDao(): StudyTargetDao
    abstract fun studySubjectDao(): StudySubjectDao
    abstract fun intellectualDao(): IntellectualDao
    abstract fun spiritualDao(): SpiritualDao
    abstract fun selfCareDao(): SelfCareDao
    abstract fun yearlyGoalDao(): YearlyGoalDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS study_targets (targetDate TEXT NOT NULL, hours INTEGER NOT NULL, minutes INTEGER NOT NULL, PRIMARY KEY(targetDate))"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS study_subjects (subject TEXT NOT NULL, completed INTEGER NOT NULL, PRIMARY KEY(subject))"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS skills (name TEXT NOT NULL, note TEXT NOT NULL, PRIMARY KEY(name))")
                database.execSQL("CREATE TABLE IF NOT EXISTS skill_routines (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, completed INTEGER NOT NULL)")
                database.execSQL("CREATE TABLE IF NOT EXISTS skill_time_records (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, date TEXT NOT NULL, skill TEXT NOT NULL, hours INTEGER NOT NULL, minutes INTEGER NOT NULL)")
                database.execSQL("CREATE TABLE IF NOT EXISTS books (title TEXT NOT NULL, author TEXT NOT NULL, category TEXT NOT NULL, currentPage INTEGER NOT NULL, totalPages INTEGER NOT NULL, completed INTEGER NOT NULL, PRIMARY KEY(title))")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS spiritual_records (date TEXT NOT NULL, activity TEXT NOT NULL, completed INTEGER NOT NULL, PRIMARY KEY(date, activity))")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS self_care_records (date TEXT NOT NULL, activity TEXT NOT NULL, completed INTEGER NOT NULL, PRIMARY KEY(date, activity))")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS skill_time_targets (targetDate TEXT NOT NULL, skill TEXT NOT NULL, hours INTEGER NOT NULL, minutes INTEGER NOT NULL, PRIMARY KEY(targetDate, skill))")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS skill_permanent_targets (skill TEXT NOT NULL, hours INTEGER NOT NULL, minutes INTEGER NOT NULL, PRIMARY KEY(skill))")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("INSERT OR REPLACE INTO spiritual_records (date, activity, completed) SELECT date, 'Quran Reading / Listening', MAX(completed) FROM spiritual_records WHERE activity IN ('Quran Reading', 'Quran Listening', 'Quran Reading / Listening') GROUP BY date")
                database.execSQL("DELETE FROM spiritual_records WHERE activity IN ('Quran Reading', 'Quran Listening')")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS study_daily_entries (date TEXT NOT NULL, subject TEXT NOT NULL, completed INTEGER NOT NULL, PRIMARY KEY(date, subject))")
                database.execSQL("CREATE TABLE IF NOT EXISTS skill_daily_entries (date TEXT NOT NULL, skill TEXT NOT NULL, completed INTEGER NOT NULL, PRIMARY KEY(date, skill))")
                database.execSQL("INSERT OR IGNORE INTO study_daily_entries (date, subject, completed) SELECT date('now','localtime'), subject, completed FROM study_subjects")
                database.execSQL("INSERT OR IGNORE INTO skill_daily_entries (date, skill, completed) SELECT date('now','localtime'), title, completed FROM skill_routines")
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS book_reading_entries (date TEXT NOT NULL, bookTitle TEXT NOT NULL, targetPages INTEGER NOT NULL, actualPages INTEGER NOT NULL, PRIMARY KEY(date, bookTitle))")
            }
        }

        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS yearly_goals (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, year INTEGER NOT NULL, title TEXT NOT NULL, description TEXT NOT NULL, completed INTEGER NOT NULL)")
                database.execSQL("CREATE TABLE IF NOT EXISTS book_reading_entries (date TEXT NOT NULL, bookTitle TEXT NOT NULL, targetPages INTEGER NOT NULL, actualPages INTEGER NOT NULL, PRIMARY KEY(date, bookTitle))")
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "revise_database"
                )
                     .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

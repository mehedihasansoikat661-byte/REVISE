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
import com.revise.app.data.local.entity.StudySubjectEntity
import com.revise.app.data.local.entity.StudyTargetEntity
import com.revise.app.data.local.entity.StudyTimeEntity

@Database(
    entities = [StudyTimeEntity::class, StudyTargetEntity::class, StudySubjectEntity::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun studyTimeDao(): StudyTimeDao
    abstract fun studyTargetDao(): StudyTargetDao
    abstract fun studySubjectDao(): StudySubjectDao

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

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "revise_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

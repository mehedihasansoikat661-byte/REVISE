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
import com.revise.app.data.local.dao.SyncChangeDao
import com.revise.app.data.local.entity.StudySubjectEntity
import com.revise.app.data.local.entity.StudyTargetEntity
import com.revise.app.data.local.entity.StudyTimeEntity
import com.revise.app.data.local.entity.SkillEntity
import com.revise.app.data.local.entity.SkillRoutineEntity
import com.revise.app.data.local.entity.SkillTimeEntity
import com.revise.app.data.local.entity.BookEntity
import com.revise.app.data.local.entity.SpiritualRecordEntity
import com.revise.app.data.local.entity.SelfCareRecordEntity
import com.revise.app.data.local.entity.SyncChangeEntity

@Database(
    entities = [StudyTimeEntity::class, StudyTargetEntity::class, StudySubjectEntity::class, SkillEntity::class, SkillRoutineEntity::class, SkillTimeEntity::class, BookEntity::class, SpiritualRecordEntity::class, SelfCareRecordEntity::class, SyncChangeEntity::class],
    version = 7,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun studyTimeDao(): StudyTimeDao
    abstract fun studyTargetDao(): StudyTargetDao
    abstract fun studySubjectDao(): StudySubjectDao
    abstract fun intellectualDao(): IntellectualDao
    abstract fun spiritualDao(): SpiritualDao
    abstract fun selfCareDao(): SelfCareDao
    abstract fun syncChangeDao(): SyncChangeDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS study_targets (targetDate TEXT NOT NULL, hours INTEGER NOT NULL, minutes INTEGER NOT NULL, PRIMARY KEY(targetDate))")
            }
        }
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS study_subjects (subject TEXT NOT NULL, completed INTEGER NOT NULL, PRIMARY KEY(subject))")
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
                database.execSQL("CREATE TABLE IF NOT EXISTS sync_changes (tableName TEXT NOT NULL, recordId TEXT NOT NULL, deleted INTEGER NOT NULL, changedAt INTEGER NOT NULL, PRIMARY KEY(tableName, recordId))")
            }
        }

        private fun installSyncTriggers(db: SupportSQLiteDatabase) {
            val specs = listOf(
                Triple("study_time", "study_time_records", "date"),
                Triple("study_target", "study_targets", "targetDate"),
                Triple("study_subject", "study_subjects", "subject"),
                Triple("skill", "skills", "name"),
                Triple("skill_routine", "skill_routines", "id"),
                Triple("skill_time", "skill_time_records", "id"),
                Triple("book", "books", "title"),
                Triple("spiritual", "spiritual_records", "date || '|' || activity"),
                Triple("self_care", "self_care_records", "date || '|' || activity")
            )
            val now = "CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER)"
            specs.forEach { (syncTable, table, key) ->
                val newKey = key.replace(Regex("\\b(date|targetDate|subject|name|id|title|activity)\\b")) { "NEW.${it.value}" }
                val oldKey = key.replace(Regex("\\b(date|targetDate|subject|name|id|title|activity)\\b")) { "OLD.${it.value}" }
                fun upsert(deleted: Int, recordKey: String) =
                    "UPDATE sync_changes SET deleted=$deleted, changedAt=MAX($now, changedAt + 1) WHERE tableName='$syncTable' AND recordId=$recordKey; " +
                    "INSERT OR IGNORE INTO sync_changes(tableName, recordId, deleted, changedAt) VALUES('$syncTable', $recordKey, $deleted, $now);"
                db.execSQL("CREATE TRIGGER IF NOT EXISTS sync_${table}_insert AFTER INSERT ON $table BEGIN ${upsert(0, newKey)} END")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS sync_${table}_update AFTER UPDATE ON $table BEGIN ${upsert(0, newKey)} END")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS sync_${table}_update_key AFTER UPDATE ON $table WHEN $oldKey != $newKey BEGIN ${upsert(1, oldKey)} END")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS sync_${table}_delete AFTER DELETE ON $table BEGIN ${upsert(1, oldKey)} END")
                db.execSQL("INSERT OR IGNORE INTO sync_changes(tableName, recordId, deleted, changedAt) SELECT '$syncTable', $key, 0, 0 FROM $table")
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "revise_database")
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            installSyncTriggers(db)
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

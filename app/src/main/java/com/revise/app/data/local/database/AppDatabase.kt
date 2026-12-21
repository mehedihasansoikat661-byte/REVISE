package com.revise.app.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.revise.app.data.local.dao.StudyTimeDao
import com.revise.app.data.local.entity.StudyTimeEntity

@Database(
    entities = [StudyTimeEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun studyTimeDao(): StudyTimeDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "revise_database"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

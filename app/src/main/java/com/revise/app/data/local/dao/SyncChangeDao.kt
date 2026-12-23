package com.revise.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.revise.app.data.local.entity.SyncChangeEntity

@Dao
interface SyncChangeDao {
    @Query("SELECT * FROM sync_changes")
    suspend fun getAll(): List<SyncChangeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replaceAll(rows: List<SyncChangeEntity>)

    @Query("DELETE FROM sync_changes")
    suspend fun clear()
}

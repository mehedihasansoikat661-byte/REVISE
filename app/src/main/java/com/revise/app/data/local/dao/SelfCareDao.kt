package com.revise.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.revise.app.data.local.entity.SelfCareRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SelfCareDao {
    @Query("SELECT * FROM self_care_records ORDER BY date DESC, activity ASC")
    fun getAllRecords(): Flow<List<SelfCareRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveRecord(record: SelfCareRecordEntity)
}

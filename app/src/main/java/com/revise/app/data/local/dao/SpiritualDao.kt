package com.revise.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.revise.app.data.local.entity.SpiritualRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SpiritualDao {
    @Query("SELECT * FROM spiritual_records ORDER BY date DESC, activity ASC")
    fun getAllRecords(): Flow<List<SpiritualRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveRecord(record: SpiritualRecordEntity)
}

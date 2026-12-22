package com.revise.app.data.local.dao
import androidx.room.*
import com.revise.app.data.local.entity.SpiritualRecordEntity
import kotlinx.coroutines.flow.Flow
@Dao
interface SpiritualDao {
 @Query("SELECT * FROM spiritual_records ORDER BY date DESC, activity ASC") fun getAllRecords(): Flow<List<SpiritualRecordEntity>>
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun saveRecord(record:SpiritualRecordEntity)
 @Query("SELECT * FROM spiritual_records") suspend fun backupRows(): List<SpiritualRecordEntity>
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun restoreRows(rows:List<SpiritualRecordEntity>)
 @Query("DELETE FROM spiritual_records") suspend fun clearRows()
}
package com.revise.app.data.local.dao
import androidx.room.*
import com.revise.app.data.local.entity.SelfCareRecordEntity
import kotlinx.coroutines.flow.Flow
@Dao
interface SelfCareDao {
 @Query("SELECT * FROM self_care_records ORDER BY date DESC, activity ASC") fun getAllRecords(): Flow<List<SelfCareRecordEntity>>
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun saveRecord(record:SelfCareRecordEntity)
 @Query("SELECT * FROM self_care_records") suspend fun backupRows(): List<SelfCareRecordEntity>
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun restoreRows(rows:List<SelfCareRecordEntity>)
 @Query("DELETE FROM self_care_records") suspend fun clearRows()
}
package com.revise.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.revise.app.data.local.entity.YearlyGoalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface YearlyGoalDao {
    @Query("SELECT * FROM yearly_goals WHERE year = :year ORDER BY completed ASC, id ASC")
    fun getGoalsForYear(year: Int): Flow<List<YearlyGoalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addGoal(goal: YearlyGoalEntity)

    @Update
    suspend fun updateGoal(goal: YearlyGoalEntity)

    @Delete
    suspend fun deleteGoal(goal: YearlyGoalEntity)

    @Query("SELECT * FROM yearly_goals ORDER BY year DESC, id ASC")
    suspend fun backupRows(): List<YearlyGoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun restoreRows(rows: List<YearlyGoalEntity>)

    @Query("DELETE FROM yearly_goals")
    suspend fun clearRows()
}

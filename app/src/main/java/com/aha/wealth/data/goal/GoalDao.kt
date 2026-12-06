package com.aha.wealth.data.goal

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalDao {
    @Query("SELECT * FROM goal")
    fun observeGoals(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goal_allocation")
    fun observeAllocations(): Flow<List<GoalAllocationEntity>>

    @Query("SELECT * FROM goal WHERE id = :id")
    suspend fun getGoal(id: String): GoalEntity?

    @Query("SELECT * FROM goal WHERE name_key = :nameKey LIMIT 1")
    suspend fun findByNameKey(nameKey: String): GoalEntity?

    @Insert
    suspend fun insertGoal(goal: GoalEntity)

    @Update
    suspend fun updateGoal(goal: GoalEntity)

    /** The goal's allocations go with it (`ON DELETE CASCADE`). */
    @Query("DELETE FROM goal WHERE id = :id")
    suspend fun deleteGoal(id: String)

    @Query("SELECT * FROM goal_allocation")
    suspend fun allocations(): List<GoalAllocationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllocation(allocation: GoalAllocationEntity)

    @Query("DELETE FROM goal_allocation WHERE goal_id = :goalId AND asset_id = :assetId")
    suspend fun deleteAllocation(
        goalId: String,
        assetId: String,
    )

    @Query("DELETE FROM goal_allocation WHERE asset_id = :assetId")
    suspend fun deleteAllocationsOfAsset(assetId: String)

    @Insert
    suspend fun insertAllocations(allocations: List<GoalAllocationEntity>)

    /** G-S6: the asset's allocations become exactly [allocations], all or nothing. */
    @Transaction
    suspend fun replaceAssetAllocations(
        assetId: String,
        allocations: List<GoalAllocationEntity>,
    ) {
        deleteAllocationsOfAsset(assetId)
        insertAllocations(allocations)
    }
}

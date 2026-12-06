package com.aha.wealth.domain.goal

import kotlinx.coroutines.flow.Flow

/** Goals and their allocations. Amounts are never stored for an allocation: they come from asset values (M7). */
interface GoalRepository {
    fun observeGoals(): Flow<List<Goal>>

    fun observeAllocations(): Flow<List<GoalAllocation>>

    suspend fun get(id: String): Goal?

    suspend fun findByNameKey(nameKey: String): Goal?

    suspend fun allocations(): List<GoalAllocation>

    suspend fun create(goal: Goal)

    suspend fun update(goal: Goal)

    /** Deletes the goal with every allocation it has (M4). */
    suspend fun delete(id: String)

    /** Adds the allocation or changes its percent. */
    suspend fun setAllocation(
        allocation: GoalAllocation,
        now: Long,
    )

    suspend fun removeAllocation(
        goalId: String,
        assetId: String,
    )

    /** G-S6: [percents] (goal id to percent) become the asset's only allocations, in one transaction. */
    suspend fun replaceAssetAllocations(
        assetId: String,
        percents: Map<String, Int>,
        now: Long,
    )
}

package com.aha.wealth.data.goal

import com.aha.wealth.domain.goal.Goal
import com.aha.wealth.domain.goal.GoalAllocation
import com.aha.wealth.domain.goal.GoalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomGoalRepository @Inject constructor(
    private val dao: GoalDao,
) : GoalRepository {
    override fun observeGoals(): Flow<List<Goal>> = dao.observeGoals().map { rows -> rows.map { it.toDomain() } }

    override fun observeAllocations(): Flow<List<GoalAllocation>> =
        dao.observeAllocations().map { rows -> rows.map { it.toDomain() } }

    override suspend fun get(id: String): Goal? = dao.getGoal(id)?.toDomain()

    override suspend fun findByNameKey(nameKey: String): Goal? = dao.findByNameKey(nameKey)?.toDomain()

    override suspend fun allocations(): List<GoalAllocation> = dao.allocations().map { it.toDomain() }

    override suspend fun create(goal: Goal) = dao.insertGoal(goal.toEntity())

    override suspend fun update(goal: Goal) = dao.updateGoal(goal.toEntity())

    override suspend fun delete(id: String) = dao.deleteGoal(id)

    override suspend fun setAllocation(
        allocation: GoalAllocation,
        now: Long,
    ) {
        val createdAt = createdAtOf(allocation.goalId, allocation.assetId) ?: now
        dao.upsertAllocation(
            GoalAllocationEntity(allocation.goalId, allocation.assetId, allocation.percent, createdAt, now),
        )
    }

    override suspend fun removeAllocation(
        goalId: String,
        assetId: String,
    ) = dao.deleteAllocation(goalId, assetId)

    override suspend fun replaceAssetAllocations(
        assetId: String,
        percents: Map<String, Int>,
        now: Long,
    ) {
        val existing = dao.allocations().filter { it.assetId == assetId }.associateBy { it.goalId }
        val rows =
            percents.map { (goalId, percent) ->
                val kept = existing[goalId]
                val updatedAt = if (kept?.percent == percent) kept.updatedAt else now
                GoalAllocationEntity(goalId, assetId, percent, kept?.createdAt ?: now, updatedAt)
            }
        dao.replaceAssetAllocations(assetId, rows)
    }

    private suspend fun createdAtOf(
        goalId: String,
        assetId: String,
    ): Long? = dao.allocations().firstOrNull { it.goalId == goalId && it.assetId == assetId }?.createdAt
}

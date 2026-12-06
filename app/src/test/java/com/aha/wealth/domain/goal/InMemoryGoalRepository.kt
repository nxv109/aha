package com.aha.wealth.domain.goal

import com.aha.wealth.core.common.NameNormalizer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Goals in memory for domain and ViewModel tests. Deleting an asset does not cascade here: see each use case. */
class InMemoryGoalRepository(
    initialGoals: List<Goal> = emptyList(),
    initialAllocations: List<GoalAllocation> = emptyList(),
) : GoalRepository {
    private val goalFlow = MutableStateFlow(initialGoals)
    private val allocationFlow = MutableStateFlow(initialAllocations)

    val goals: List<Goal> get() = goalFlow.value
    val allocationList: List<GoalAllocation> get() = allocationFlow.value

    override fun observeGoals(): Flow<List<Goal>> = goalFlow

    override fun observeAllocations(): Flow<List<GoalAllocation>> = allocationFlow

    override suspend fun get(id: String): Goal? = goalFlow.value.firstOrNull { it.id == id }

    override suspend fun findByNameKey(nameKey: String): Goal? =
        goalFlow.value.firstOrNull { NameNormalizer.key(it.name) == nameKey }

    override suspend fun allocations(): List<GoalAllocation> = allocationFlow.value

    override suspend fun create(goal: Goal) = goalFlow.update { it + goal }

    override suspend fun update(goal: Goal) =
        goalFlow.update { list ->
            list.map {
                if (it.id ==
                    goal.id
                ) {
                    goal
                } else {
                    it
                }
            }
        }

    override suspend fun delete(id: String) {
        goalFlow.update { list -> list.filterNot { it.id == id } }
        allocationFlow.update { list -> list.filterNot { it.goalId == id } }
    }

    override suspend fun setAllocation(
        allocation: GoalAllocation,
        now: Long,
    ) = allocationFlow.update { list ->
        list.filterNot { it.goalId == allocation.goalId && it.assetId == allocation.assetId } + allocation
    }

    override suspend fun removeAllocation(
        goalId: String,
        assetId: String,
    ) = allocationFlow.update { list -> list.filterNot { it.goalId == goalId && it.assetId == assetId } }

    override suspend fun replaceAssetAllocations(
        assetId: String,
        percents: Map<String, Int>,
        now: Long,
    ) = allocationFlow.update { list ->
        list.filterNot { it.assetId == assetId } +
            percents.map { (goalId, percent) -> GoalAllocation(goalId, assetId, percent) }
    }
}

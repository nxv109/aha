package com.aha.wealth.domain.goal

import com.aha.wealth.core.common.DefaultDispatcher
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.ObserveAssetsUseCase
import com.aha.wealth.domain.goal.allocation.AllocatedAsset
import com.aha.wealth.domain.goal.allocation.AllocationRules
import com.aha.wealth.domain.goal.allocation.GoalProgress
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import java.math.BigDecimal
import javax.inject.Inject

/** One asset seen from a goal: [asset] carries this goal's share (0 when none), [free] what the other goals leave. */
data class AllocationChoice(
    val asset: AllocatedAsset,
    val free: Int,
) {
    /** "≈ {x}" on a G-S4 row: the whole free part of the asset (M7). */
    val freeAmount: BigDecimal get() = asset.copy(percent = free).amount
}

data class AllocationChoices(
    val goal: Goal,
    /** M8: what the goal still lacks; null once it has enough. */
    val missing: BigDecimal?,
    /** Tracked assets largest value first, then stopped ones. */
    val assets: List<AllocationChoice>,
) {
    /** G-S4 (M6): tracked assets with room left that this goal does not hold yet. */
    val candidates: List<AllocationChoice>
        get() = assets.filter { it.asset.status == AssetStatus.TRACKED && it.asset.percent == 0 && it.free > 0 }

    fun of(assetId: String): AllocationChoice? = assets.firstOrNull { it.asset.assetId == assetId }
}

/** G-S4 and G-S5: every asset with this goal's share and the room left; null once the goal is gone. */
class ObserveAllocationChoicesUseCase @Inject constructor(
    private val goals: GoalRepository,
    private val observeAssets: ObserveAssetsUseCase,
    @param:DefaultDispatcher private val dispatcher: CoroutineDispatcher,
) {
    operator fun invoke(goalId: String): Flow<AllocationChoices?> =
        combine(goals.observeGoals(), goals.observeAllocations(), observeAssets()) { goalList, allocations, overview ->
            val goal = goalList.firstOrNull { it.id == goalId } ?: return@combine null
            val held = allocations.filter { it.goalId == goalId }.associate { it.assetId to it.percent }
            val choices =
                (overview.tracked + overview.stopped).map { item ->
                    AllocationChoice(
                        asset =
                            AllocatedAsset(
                                assetId = item.asset.id,
                                name = item.asset.name,
                                platformName = item.platformName,
                                status = item.asset.status,
                                currentValue = item.current.value,
                                percent = held[item.asset.id] ?: 0,
                            ),
                        free = AllocationRules.freePercent(item.asset.id, allocations, exceptGoalId = goalId),
                    )
                }
            val progress = GoalProgress.of(goal.targetAmount, allocatedAssetsOf(goalId, allocations, overview))
            AllocationChoices(goal, progress.missing, choices)
        }.flowOn(dispatcher)
}

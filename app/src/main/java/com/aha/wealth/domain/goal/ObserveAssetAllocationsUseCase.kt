package com.aha.wealth.domain.goal

import com.aha.wealth.core.common.DefaultDispatcher
import com.aha.wealth.domain.asset.ObserveAssetsUseCase
import com.aha.wealth.domain.goal.allocation.AllocatedAsset
import com.aha.wealth.domain.goal.allocation.AllocationRules
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import java.math.BigDecimal
import java.text.Collator
import java.util.Locale
import javax.inject.Inject

/** One goal holding part of an asset (S7). */
data class AssetGoalShare(
    val goal: Goal,
    val percent: Int,
    val amount: BigDecimal,
)

data class AssetAllocations(
    /** Largest percent first. */
    val shares: List<AssetGoalShare>,
    val freePercent: Int,
    val freeAmount: BigDecimal,
    /** G-S6: the active goals (M12), then every other goal already holding part of the asset. */
    val editableGoals: List<Goal>,
)

private val largestFirstThenName: Comparator<AssetGoalShare> =
    compareByDescending<AssetGoalShare> { it.percent }
        .thenBy(Collator.getInstance(Locale.forLanguageTag("vi-VN"))) { it.goal.name }

/** S7 and G-S6: how an asset is split between goals; null once the asset is gone. */
class ObserveAssetAllocationsUseCase @Inject constructor(
    private val goals: GoalRepository,
    private val observeAssets: ObserveAssetsUseCase,
    @param:DefaultDispatcher private val dispatcher: CoroutineDispatcher,
) {
    operator fun invoke(assetId: String): Flow<AssetAllocations?> =
        combine(goals.observeGoals(), goals.observeAllocations(), observeAssets()) { goalList, allocations, overview ->
            val item =
                (overview.tracked + overview.stopped).firstOrNull { it.asset.id == assetId } ?: return@combine null

            fun valued(percent: Int) =
                AllocatedAsset(
                    assetId,
                    item.asset.name,
                    item.platformName,
                    item.asset.status,
                    item.current.value,
                    percent,
                ).amount
            val byId = goalList.associateBy { it.id }
            val shares =
                allocations
                    .filter { it.assetId == assetId }
                    .mapNotNull { allocation ->
                        byId[allocation.goalId]?.let {
                            AssetGoalShare(
                                it,
                                allocation.percent,
                                valued(allocation.percent),
                            )
                        }
                    }.sortedWith(largestFirstThenName)
            val holding = shares.map { it.goal }.filter { it.status != GoalStatus.ACTIVE }
            val free = AllocationRules.freePercent(assetId, allocations)
            AssetAllocations(
                shares = shares,
                freePercent = free,
                freeAmount = valued(free),
                editableGoals =
                    GoalOrder.active(goalList.filter { it.status == GoalStatus.ACTIVE }) +
                        GoalOrder.byLatestChange(holding),
            )
        }.flowOn(dispatcher)
}

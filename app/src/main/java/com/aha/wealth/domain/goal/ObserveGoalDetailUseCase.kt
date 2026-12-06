package com.aha.wealth.domain.goal

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.DefaultDispatcher
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.asset.ObserveAssetsUseCase
import com.aha.wealth.domain.goal.allocation.AllocatedAsset
import com.aha.wealth.domain.goal.allocation.GoalHistory
import com.aha.wealth.domain.history.MonthlyPoint
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import java.text.Collator
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject

data class GoalDetail(
    val summary: GoalSummary,
    /** M10: up to six months, the last one today. */
    val history: List<MonthlyPoint>,
    /** Largest amount first. */
    val assets: List<AllocatedAsset>,
)

private val largestFirstThenName: Comparator<AllocatedAsset> =
    compareByDescending<AllocatedAsset> { it.amount }
        .thenBy(Collator.getInstance(Locale.forLanguageTag("vi-VN"))) { it.name }

/** G-S2: one goal with its assets and history; null once the goal is gone. */
class ObserveGoalDetailUseCase @Inject constructor(
    private val goals: GoalRepository,
    private val assets: AssetRepository,
    private val observeAssets: ObserveAssetsUseCase,
    private val clock: Clock,
    private val zoneId: ZoneId,
    @param:DefaultDispatcher private val dispatcher: CoroutineDispatcher,
) {
    operator fun invoke(goalId: String): Flow<GoalDetail?> =
        combine(
            goals.observeGoals(),
            goals.observeAllocations(),
            observeAssets(),
            assets.observeValuationTimeline(),
        ) { goalList, allocations, overview, timelines ->
            val goal = goalList.firstOrNull { it.id == goalId } ?: return@combine null
            val today = Instant.ofEpochMilli(clock.nowMillis()).atZone(zoneId).toLocalDate()
            val allocated = allocatedAssetsOf(goalId, allocations, overview)
            GoalDetail(
                summary = GoalSummary.of(goal, allocated, today),
                history =
                    GoalHistory.lastSixMonths(
                        allocated.associate { it.assetId to it.percent },
                        timelines,
                        today,
                        zoneId,
                    ),
                assets = allocated.sortedWith(largestFirstThenName),
            )
        }.flowOn(dispatcher)
}

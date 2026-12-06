package com.aha.wealth.domain.goal

import com.aha.wealth.core.common.DefaultDispatcher
import com.aha.wealth.domain.asset.ObserveAssetsUseCase
import com.aha.wealth.domain.asset.SharePercent
import com.aha.wealth.domain.goal.allocation.GoalProgress
import com.aha.wealth.domain.goal.allocation.Progress
import com.aha.wealth.domain.goal.allocation.Unallocated
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import java.math.BigDecimal
import java.text.Collator
import java.util.Locale
import javax.inject.Inject

/** One row of the "Mục tiêu" tab on S0. */
data class GoalShare(
    val goal: Goal,
    val progress: Progress,
    /** What the goal holds as a part of the total, null when the total is 0. */
    val sharePercent: BigDecimal?,
)

data class GoalShares(
    val goals: List<GoalShare>,
    val unallocated: BigDecimal,
    val unallocatedShare: BigDecimal?,
)

/** M12: largest held first; equal amounts by Vietnamese name order. */
private val largestFirstThenName: Comparator<GoalShare> =
    compareByDescending<GoalShare> { it.progress.held }
        .thenBy(Collator.getInstance(Locale.forLanguageTag("vi-VN"))) { it.goal.name }

/** The "Mục tiêu" tab on S0: every goal holding something, whatever its status, then the unallocated part (M11). */
class ObserveGoalSharesUseCase @Inject constructor(
    private val goals: GoalRepository,
    private val observeAssets: ObserveAssetsUseCase,
    @param:DefaultDispatcher private val dispatcher: CoroutineDispatcher,
) {
    operator fun invoke(): Flow<GoalShares> =
        combine(goals.observeGoals(), goals.observeAllocations(), observeAssets()) { goalList, allocations, overview ->
            val shares =
                goalList
                    .map { goal ->
                        val progress =
                            GoalProgress.of(
                                goal.targetAmount,
                                allocatedAssetsOf(goal.id, allocations, overview),
                            )
                        GoalShare(goal, progress, SharePercent.of(progress.held, overview.total))
                    }.filter { it.progress.held.signum() > 0 }
                    .sortedWith(largestFirstThenName)
            val unallocated =
                Unallocated.of(
                    overview.total,
                    shares.fold(BigDecimal.ZERO) { sum, it ->
                        sum +
                            it.progress.held
                    },
                )
            GoalShares(shares, unallocated, SharePercent.of(unallocated, overview.total))
        }.flowOn(dispatcher)
}

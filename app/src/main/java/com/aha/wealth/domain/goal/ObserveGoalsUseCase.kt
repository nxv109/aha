package com.aha.wealth.domain.goal

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.DefaultDispatcher
import com.aha.wealth.domain.asset.ObserveAssetsUseCase
import com.aha.wealth.domain.asset.SharePercent
import com.aha.wealth.domain.goal.allocation.AllocatedAsset
import com.aha.wealth.domain.goal.allocation.GoalProgress
import com.aha.wealth.domain.goal.allocation.PaceHint
import com.aha.wealth.domain.goal.allocation.Progress
import com.aha.wealth.domain.goal.allocation.Unallocated
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject

/** One goal on G-S1: its progress (M7, M8), pace hint (M9) and months to its deadline, null without one. */
data class GoalSummary(
    val goal: Goal,
    val progress: Progress,
    val pace: PaceHint?,
    val monthsLeft: Int?,
) {
    companion object {
        fun of(
            goal: Goal,
            assets: List<AllocatedAsset>,
            today: LocalDate,
        ): GoalSummary {
            val progress = GoalProgress.of(goal.targetAmount, assets)
            return GoalSummary(
                goal = goal,
                progress = progress,
                pace = PaceHint.of(goal, progress, today),
                monthsLeft = goal.targetMonth?.let { GoalDeadline.monthsLeft(it, YearMonth.from(today)) },
            )
        }
    }
}

data class GoalsOverview(
    val total: BigDecimal,
    /** The part of the total held by goals, null when the total is 0. */
    val allocatedShare: BigDecimal?,
    val unallocated: BigDecimal,
    val active: List<GoalSummary>,
    val paused: List<GoalSummary>,
    val completed: List<GoalSummary>,
) {
    val isEmpty: Boolean get() = active.isEmpty() && paused.isEmpty() && completed.isEmpty()
}

/** G-S1, from the same overview as S0, so "Tổng tài sản" and "Chưa phân bổ" never disagree (M11, M13). */
class ObserveGoalsUseCase @Inject constructor(
    private val goals: GoalRepository,
    private val observeAssets: ObserveAssetsUseCase,
    private val clock: Clock,
    private val zoneId: ZoneId,
    @param:DefaultDispatcher private val dispatcher: CoroutineDispatcher,
) {
    operator fun invoke(): Flow<GoalsOverview> =
        combine(goals.observeGoals(), goals.observeAllocations(), observeAssets()) { goalList, allocations, overview ->
            // Read at each emission, so a new month shows on the next one.
            val today = Instant.ofEpochMilli(clock.nowMillis()).atZone(zoneId).toLocalDate()
            val summaries =
                goalList.associateWith { GoalSummary.of(it, allocatedAssetsOf(it.id, allocations, overview), today) }
            val held = summaries.values.fold(BigDecimal.ZERO) { sum, it -> sum + it.progress.held }

            fun of(status: GoalStatus) = goalList.filter { it.status == status }
            GoalsOverview(
                total = overview.total,
                allocatedShare = SharePercent.of(held, overview.total),
                unallocated = Unallocated.of(overview.total, held),
                active = GoalOrder.active(of(GoalStatus.ACTIVE)).map(summaries::getValue),
                paused = GoalOrder.byLatestChange(of(GoalStatus.PAUSED)).map(summaries::getValue),
                completed = GoalOrder.byLatestChange(of(GoalStatus.COMPLETED)).map(summaries::getValue),
            )
        }.flowOn(dispatcher)
}

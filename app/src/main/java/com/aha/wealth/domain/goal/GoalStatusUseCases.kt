package com.aha.wealth.domain.goal

import com.aha.wealth.core.common.Clock
import javax.inject.Inject

/** M3: pause, complete or resume a goal. Returns false when the goal is gone or the change is not allowed. */
class ChangeGoalStatusUseCase @Inject constructor(
    private val repository: GoalRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(
        id: String,
        status: GoalStatus,
    ): Boolean {
        val goal = repository.get(id) ?: return false
        if (!goal.status.canBecome(status)) return false
        val now = clock.nowMillis()
        repository.update(
            goal.copy(
                status = status,
                statusChangedAt = now.takeIf { status != GoalStatus.ACTIVE },
                updatedAt = now,
            ),
        )
        return true
    }
}

/** M4: deletes the goal and its allocations. Returns false when it was already gone. */
class DeleteGoalUseCase @Inject constructor(
    private val repository: GoalRepository,
) {
    suspend operator fun invoke(id: String): Boolean {
        repository.get(id) ?: return false
        repository.delete(id)
        return true
    }
}

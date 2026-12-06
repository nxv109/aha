package com.aha.wealth.domain.goal

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.NameNormalizer
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

/** Changes a goal's fields; its status and allocations stay as they are. */
class UpdateGoalUseCase @Inject constructor(
    private val repository: GoalRepository,
    private val clock: Clock,
    private val zoneId: ZoneId,
) {
    suspend operator fun invoke(
        id: String,
        input: GoalInput,
    ): GoalResult {
        val stored = repository.get(id) ?: return GoalResult.Missing
        val now = clock.nowMillis()
        val today = Instant.ofEpochMilli(now).atZone(zoneId).toLocalDate()
        val name = NameNormalizer.displayName(input.name)
        val errors = GoalValidation.validate(input, today, previousMonth = stored.targetMonth).toMutableSet()
        val clash = name.takeIf { it.isNotEmpty() }?.let { repository.findByNameKey(NameNormalizer.key(it)) }
        if (clash != null && clash.id != id) errors += GoalError.NameTaken
        if (errors.isNotEmpty()) return GoalResult.Invalid(errors)

        repository.update(
            stored.copy(
                name = name,
                targetAmount = checkNotNull(GoalValidation.targetAmount(input.targetAmount)),
                targetMonth = input.targetMonth,
                description = GoalValidation.description(input.description),
                updatedAt = now,
            ),
        )
        return GoalResult.Saved(id)
    }
}

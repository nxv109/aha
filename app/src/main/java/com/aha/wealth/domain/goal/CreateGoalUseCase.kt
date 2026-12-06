package com.aha.wealth.domain.goal

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.IdGenerator
import com.aha.wealth.core.common.NameNormalizer
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

class CreateGoalUseCase @Inject constructor(
    private val repository: GoalRepository,
    private val idGenerator: IdGenerator,
    private val clock: Clock,
    private val zoneId: ZoneId,
) {
    suspend operator fun invoke(input: GoalInput): GoalResult {
        val now = clock.nowMillis()
        val name = NameNormalizer.displayName(input.name)
        val errors =
            GoalValidation
                .validate(
                    input,
                    Instant.ofEpochMilli(now).atZone(zoneId).toLocalDate(),
                ).toMutableSet()
        if (name.isNotEmpty() &&
            repository.findByNameKey(NameNormalizer.key(name)) != null
        ) {
            errors += GoalError.NameTaken
        }
        if (errors.isNotEmpty()) return GoalResult.Invalid(errors)

        val goal =
            Goal(
                id = idGenerator.newId(),
                name = name,
                targetAmount = checkNotNull(GoalValidation.targetAmount(input.targetAmount)),
                targetMonth = input.targetMonth,
                description = GoalValidation.description(input.description),
                status = GoalStatus.ACTIVE,
                statusChangedAt = null,
                createdAt = now,
                updatedAt = now,
            )
        repository.create(goal)
        return GoalResult.Saved(goal.id)
    }
}

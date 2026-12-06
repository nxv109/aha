package com.aha.wealth.data.goal

import com.aha.wealth.core.common.NameNormalizer
import com.aha.wealth.domain.goal.Goal
import com.aha.wealth.domain.goal.GoalAllocation
import com.aha.wealth.domain.goal.GoalStatus
import java.math.BigDecimal
import java.time.YearMonth

private const val VND = "VND"

fun Goal.toEntity() =
    GoalEntity(
        id = id,
        name = name,
        nameKey = NameNormalizer.key(name),
        targetAmount = targetAmount.toPlainString(),
        currency = VND,
        targetMonth = targetMonth?.toString(),
        description = description,
        status = status.name,
        statusChangedAt = statusChangedAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

fun GoalEntity.toDomain() =
    Goal(
        id = id,
        name = name,
        targetAmount = BigDecimal(targetAmount),
        targetMonth = targetMonth?.let(YearMonth::parse),
        description = description,
        status = GoalStatus.valueOf(status),
        statusChangedAt = statusChangedAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

fun GoalAllocationEntity.toDomain() = GoalAllocation(goalId = goalId, assetId = assetId, percent = percent)

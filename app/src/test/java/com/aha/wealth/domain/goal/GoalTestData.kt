package com.aha.wealth.domain.goal

import java.math.BigDecimal
import java.time.YearMonth

fun storedGoal(
    id: String = "emergency",
    name: String = "Quỹ khẩn cấp",
    target: String = "200000000",
    month: YearMonth? = YearMonth.of(2027, 6),
    status: GoalStatus = GoalStatus.ACTIVE,
    statusChangedAt: Long? = null,
    description: String? = null,
) = Goal(
    id = id,
    name = name,
    targetAmount = BigDecimal(target),
    targetMonth = month,
    description = description,
    status = status,
    statusChangedAt = statusChangedAt,
    createdAt = 1L,
    updatedAt = 1L,
)

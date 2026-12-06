package com.aha.wealth.domain.goal

import java.math.BigDecimal
import java.time.YearMonth

/** A financial goal (F-011). Money is VND only. */
data class Goal(
    val id: String,
    val name: String,
    val targetAmount: BigDecimal,
    val targetMonth: YearMonth?,
    val description: String?,
    val status: GoalStatus,
    val statusChangedAt: Long?,
    val createdAt: Long,
    val updatedAt: Long,
)

enum class GoalStatus {
    ACTIVE,
    PAUSED,
    COMPLETED,
    ;

    /** M3: an active goal pauses or completes; a paused or completed one only resumes. */
    fun canBecome(next: GoalStatus): Boolean = if (this == ACTIVE) next != ACTIVE else next == ACTIVE
}

/** A whole percent (1–100) of one asset's value given to one goal (F-012). */
data class GoalAllocation(
    val goalId: String,
    val assetId: String,
    val percent: Int,
)

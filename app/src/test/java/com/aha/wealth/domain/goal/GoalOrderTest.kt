package com.aha.wealth.domain.goal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.YearMonth

class GoalOrderTest {
    private fun goal(
        name: String,
        month: YearMonth? = null,
        status: GoalStatus = GoalStatus.ACTIVE,
        changedAt: Long? = null,
    ) = Goal(
        id = name,
        name = name,
        targetAmount = BigDecimal("1000"),
        targetMonth = month,
        description = null,
        status = status,
        statusChangedAt = changedAt,
        createdAt = 0,
        updatedAt = 0,
    )

    @Test
    fun activeGoalsComeByDeadlineThenNameWithNoDeadlineLast() {
        val goals =
            listOf(
                goal("Không hạn"),
                goal("Bé đi học", YearMonth.of(2027, 6)),
                goal("Mua xe", YearMonth.of(2027, 1)),
                goal("Ăn Tết", YearMonth.of(2027, 6)),
            )

        assertEquals(listOf("Mua xe", "Ăn Tết", "Bé đi học", "Không hạn"), GoalOrder.active(goals).map { it.name })
    }

    @Test
    fun pausedAndCompletedGoalsComeByLatestStatusChangeFirst() {
        val goals =
            listOf(
                goal("Cũ", status = GoalStatus.PAUSED, changedAt = 100),
                goal("Mới", status = GoalStatus.PAUSED, changedAt = 300),
                goal("Giữa", status = GoalStatus.PAUSED, changedAt = 200),
            )

        assertEquals(listOf("Mới", "Giữa", "Cũ"), GoalOrder.byLatestChange(goals).map { it.name })
    }

    @Test
    fun anActiveGoalPausesOrCompletesAndTheOthersOnlyResume() {
        assertTrue(GoalStatus.ACTIVE.canBecome(GoalStatus.PAUSED))
        assertTrue(GoalStatus.ACTIVE.canBecome(GoalStatus.COMPLETED))
        assertFalse(GoalStatus.ACTIVE.canBecome(GoalStatus.ACTIVE))
        assertTrue(GoalStatus.PAUSED.canBecome(GoalStatus.ACTIVE))
        assertFalse(GoalStatus.PAUSED.canBecome(GoalStatus.COMPLETED))
        assertTrue(GoalStatus.COMPLETED.canBecome(GoalStatus.ACTIVE))
        assertFalse(GoalStatus.COMPLETED.canBecome(GoalStatus.PAUSED))
    }

    @Test
    fun monthsLeftCountsWholeMonthsFromThisMonth() {
        val now = YearMonth.of(2026, 12)

        assertEquals(6, GoalDeadline.monthsLeft(YearMonth.of(2027, 6), now))
        assertEquals(0, GoalDeadline.monthsLeft(YearMonth.of(2026, 12), now))
        assertEquals(-2, GoalDeadline.monthsLeft(YearMonth.of(2026, 10), now))
    }
}

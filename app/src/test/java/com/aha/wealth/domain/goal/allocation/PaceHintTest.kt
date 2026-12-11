package com.aha.wealth.domain.goal.allocation

import com.aha.wealth.domain.goal.Goal
import com.aha.wealth.domain.goal.GoalStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

class PaceHintTest {
    private val today = LocalDate.of(2026, 12, 6)

    private fun goal(
        month: YearMonth?,
        status: GoalStatus = GoalStatus.ACTIVE,
    ) = Goal("g", "Quỹ khẩn cấp", BigDecimal("200000000"), month, null, status, null, 0, 0)

    private fun missing(amount: String?) = Progress(BigDecimal.ZERO, 0, amount?.let(::BigDecimal))

    @Test
    fun theMonthsLeftIncludeTheDeadlineMonthAndTheAmountRoundsUpToAThousand() {
        val hint = PaceHint.of(goal(YearMonth.of(2027, 6)), missing("30000000"), today)

        assertEquals(PaceHint.PerMonth(BigDecimal("4286000")), hint)
    }

    @Test
    fun aDeadlineThisMonthAsksForAllThatIsMissing() {
        assertEquals(
            PaceHint.PerMonth(BigDecimal("1001000")),
            PaceHint.of(goal(YearMonth.of(2026, 12)), missing("1000001"), today),
        )
    }

    @Test
    fun aPassedDeadlineIsOverdue() {
        assertEquals(PaceHint.Overdue, PaceHint.of(goal(YearMonth.of(2026, 11)), missing("1"), today))
    }

    @Test
    fun aTypedTargetAndDeadlineGiveThePaceBeforeTheGoalExists() {
        assertEquals(
            PaceHint.PerMonth(BigDecimal("28572000")),
            PaceHint.ofMissing(BigDecimal("200000000"), YearMonth.of(2027, 6), today),
        )
        assertEquals(PaceHint.Overdue, PaceHint.ofMissing(BigDecimal("200000000"), YearMonth.of(2026, 11), today))
    }

    @Test
    fun noHintWithoutADeadlineWhenEnoughOrWhenNotActive() {
        assertNull(PaceHint.of(goal(null), missing("1"), today))
        assertNull(PaceHint.of(goal(YearMonth.of(2027, 6)), missing(null), today))
        assertNull(PaceHint.of(goal(YearMonth.of(2027, 6), GoalStatus.PAUSED), missing("1"), today))
        assertNull(PaceHint.of(goal(YearMonth.of(2026, 1), GoalStatus.COMPLETED), missing("1"), today))
    }
}

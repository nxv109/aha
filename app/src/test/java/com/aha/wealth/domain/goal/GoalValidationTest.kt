package com.aha.wealth.domain.goal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

class GoalValidationTest {
    private val today = LocalDate.of(2026, 12, 6)

    private fun input(
        name: String = "Quỹ khẩn cấp",
        target: String = "200.000.000",
        month: YearMonth? = null,
        description: String = "",
    ) = GoalInput(name = name, targetAmount = target, targetMonth = month, description = description)

    @Test
    fun aValidGoalHasNoErrors() {
        assertTrue(GoalValidation.validate(input(month = YearMonth.of(2027, 6)), today).isEmpty())
    }

    @Test
    fun aNameHasOneToFiftyCharactersAfterNormalizing() {
        assertTrue(GoalValidation.validate(input(name = "ạ".repeat(50)), today).isEmpty())
        assertEquals(setOf(GoalError.NameTooLong), GoalValidation.validate(input(name = "ạ".repeat(51)), today))
        assertEquals(setOf(GoalError.NameEmpty), GoalValidation.validate(input(name = "   "), today))
    }

    @Test
    fun theTargetIsAWholeNumberAboveZero() {
        listOf("", "0", "1,5", "abc", "-5").forEach {
            assertEquals(it, setOf(GoalError.TargetInvalid), GoalValidation.validate(input(target = it), today))
        }
        assertTrue(GoalValidation.validate(input(target = "1"), today).isEmpty())
        assertEquals(BigDecimal("200000000"), GoalValidation.targetAmount("200.000.000"))
        assertNull(GoalValidation.targetAmount("0"))
    }

    @Test
    fun aDescriptionHasAtMostFiveHundredCharactersAndBlankMeansNone() {
        assertTrue(GoalValidation.validate(input(description = "ạ".repeat(500)), today).isEmpty())
        assertEquals(
            setOf(GoalError.DescriptionTooLong),
            GoalValidation.validate(input(description = "ạ".repeat(501)), today),
        )
        assertNull(GoalValidation.description("   "))
        assertEquals("Cho con đi học", GoalValidation.description("  Cho con đi học "))
    }

    @Test
    fun aNewDeadlineIsThisMonthOrLater() {
        assertEquals(
            setOf(GoalError.MonthInPast),
            GoalValidation.validate(input(month = YearMonth.of(2026, 11)), today),
        )
        assertTrue(GoalValidation.validate(input(month = YearMonth.of(2026, 12)), today).isEmpty())
    }

    @Test
    fun anEditKeepsAPastDeadlineButCannotMoveToAnotherPastMonth() {
        val kept = GoalValidation.validate(input(month = YearMonth.of(2026, 10)), today, YearMonth.of(2026, 10))
        val moved = GoalValidation.validate(input(month = YearMonth.of(2026, 11)), today, YearMonth.of(2026, 10))

        assertTrue(kept.isEmpty())
        assertEquals(setOf(GoalError.MonthInPast), moved)
    }

    @Test
    fun everyBrokenRuleIsReportedAtOnce() {
        val errors =
            GoalValidation.validate(
                input(name = "", target = "0", month = YearMonth.of(2026, 1), description = "a".repeat(501)),
                today,
            )

        assertEquals(
            setOf(GoalError.NameEmpty, GoalError.TargetInvalid, GoalError.MonthInPast, GoalError.DescriptionTooLong),
            errors,
        )
    }
}

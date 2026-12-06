package com.aha.wealth.domain.goal

import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.testNow
import com.aha.wealth.domain.asset.testZone
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.YearMonth

class UpdateGoalUseCaseTest {
    private fun useCase(repository: GoalRepository) = UpdateGoalUseCase(repository, fixedAssetClock, testZone)

    @Test
    fun anEditKeepsTheStatusAndChangesTheFields() =
        runTest {
            val stored = storedGoal(status = GoalStatus.PAUSED, statusChangedAt = 5L)
            val repository = InMemoryGoalRepository(listOf(stored))

            val result = useCase(repository)("emergency", GoalInput("quỹ khẩn cấp", "250.000.000", null, "Sáu tháng"))

            assertEquals(GoalResult.Saved("emergency"), result)
            assertEquals(
                stored.copy(
                    name = "quỹ khẩn cấp",
                    targetAmount = BigDecimal("250000000"),
                    targetMonth = null,
                    description = "Sáu tháng",
                    updatedAt = testNow,
                ),
                repository.goals.single(),
            )
        }

    @Test
    fun anotherGoalsNameIsRefused() =
        runTest {
            val repository = InMemoryGoalRepository(listOf(storedGoal(), storedGoal(id = "car", name = "Mua xe")))

            val result = useCase(repository)("car", GoalInput("Quỹ khẩn cấp", "1", null, ""))

            assertEquals(GoalResult.Invalid(setOf(GoalError.NameTaken)), result)
        }

    @Test
    fun aPassedDeadlineMayBeKeptButNotMovedToAnotherPastMonth() =
        runTest {
            val repository = InMemoryGoalRepository(listOf(storedGoal(month = YearMonth.of(2026, 10))))

            val kept = useCase(repository)("emergency", GoalInput("Quỹ khẩn cấp", "1", YearMonth.of(2026, 10), ""))
            val moved = useCase(repository)("emergency", GoalInput("Quỹ khẩn cấp", "1", YearMonth.of(2026, 11), ""))

            assertEquals(GoalResult.Saved("emergency"), kept)
            assertEquals(GoalResult.Invalid(setOf(GoalError.MonthInPast)), moved)
        }

    @Test
    fun aGoalThatIsGoneIsMissing() =
        runTest {
            assertEquals(GoalResult.Missing, useCase(InMemoryGoalRepository())("x", GoalInput("A", "1", null, "")))
        }
}

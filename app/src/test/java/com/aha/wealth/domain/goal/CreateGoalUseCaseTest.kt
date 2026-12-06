package com.aha.wealth.domain.goal

import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.sequentialIds
import com.aha.wealth.domain.asset.testNow
import com.aha.wealth.domain.asset.testZone
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.YearMonth

class CreateGoalUseCaseTest {
    private fun useCase(repository: GoalRepository) =
        CreateGoalUseCase(repository, sequentialIds(), fixedAssetClock, testZone)

    @Test
    fun aValidGoalIsSavedActiveWithANormalizedName() =
        runTest {
            val repository = InMemoryGoalRepository()

            val result =
                useCase(repository)(GoalInput("  Quỹ   khẩn cấp ", "200.000.000", YearMonth.of(2027, 6), "  "))

            assertEquals(GoalResult.Saved("id-1"), result)
            assertEquals(
                Goal(
                    id = "id-1",
                    name = "Quỹ khẩn cấp",
                    targetAmount = BigDecimal("200000000"),
                    targetMonth = YearMonth.of(2027, 6),
                    description = null,
                    status = GoalStatus.ACTIVE,
                    statusChangedAt = null,
                    createdAt = testNow,
                    updatedAt = testNow,
                ),
                repository.goals.single(),
            )
        }

    @Test
    fun aNameTakenByAGoalOfAnyStatusIsRefused() =
        runTest {
            val repository =
                InMemoryGoalRepository(listOf(storedGoal(status = GoalStatus.PAUSED, statusChangedAt = 5L)))

            val result = useCase(repository)(GoalInput("quỹ KHẨN cấp", "1", null, ""))

            assertEquals(GoalResult.Invalid(setOf(GoalError.NameTaken)), result)
            assertEquals(1, repository.goals.size)
        }

    @Test
    fun aPastDeadlineIsRefusedAgainstTodayOfTheClock() =
        runTest {
            val result = useCase(InMemoryGoalRepository())(GoalInput("Mua xe", "1", YearMonth.of(2026, 11), ""))

            assertEquals(GoalResult.Invalid(setOf(GoalError.MonthInPast)), result)
        }
}

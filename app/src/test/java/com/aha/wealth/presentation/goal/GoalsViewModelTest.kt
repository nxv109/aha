package com.aha.wealth.presentation.goal

import app.cash.turbine.test
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.goal.GoalSample
import com.aha.wealth.domain.goal.InMemoryGoalRepository
import com.aha.wealth.domain.goal.ObserveGoalsUseCase
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class GoalsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun viewModel(goals: InMemoryGoalRepository) =
        GoalsViewModel(
            ObserveGoalsUseCase(goals, GoalSample.observeAssets(), fixedAssetClock, testZone, Dispatchers.Unconfined),
        )

    @Test
    fun theStateFollowsTheGoals() =
        runTest {
            val goals = InMemoryGoalRepository()

            viewModel(goals).uiState.test {
                val first = awaitItem()
                val empty = if (first is GoalsUiState.Loading) awaitItem() else first
                assertTrue((empty as GoalsUiState.Content).overview.isEmpty)

                goals.create(GoalSample.emergency)
                val content = awaitItem() as GoalsUiState.Content
                assertEquals(listOf("emergency"), content.overview.active.map { it.goal.id })
            }
        }
}

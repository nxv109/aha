package com.aha.wealth.presentation.goal

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.aha.wealth.core.navigation.GoalRoutes
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.goal.ChangeGoalStatusUseCase
import com.aha.wealth.domain.goal.DeleteGoalUseCase
import com.aha.wealth.domain.goal.GoalRepository
import com.aha.wealth.domain.goal.GoalSample
import com.aha.wealth.domain.goal.GoalStatus
import com.aha.wealth.domain.goal.InMemoryGoalRepository
import com.aha.wealth.domain.goal.ObserveGoalDetailUseCase
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class GoalDetailViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val goals = InMemoryGoalRepository(listOf(GoalSample.emergency), GoalSample.emergencyAllocations)

    private fun viewModel(
        id: String = "emergency",
        deleteGoal: DeleteGoalUseCase = DeleteGoalUseCase(goals),
    ): GoalDetailViewModel {
        val assets = GoalSample.assetRepository()
        return GoalDetailViewModel(
            SavedStateHandle(mapOf(GoalRoutes.ARG_ID to id)),
            ObserveGoalDetailUseCase(
                goals,
                assets,
                GoalSample.observeAssets(assets),
                fixedAssetClock,
                testZone,
                Dispatchers.Unconfined,
            ),
            ChangeGoalStatusUseCase(goals, fixedAssetClock),
            deleteGoal,
        )
    }

    @Test
    fun theGoalLoadsAndAStatusChangeIsConfirmed() =
        runTest {
            val viewModel = viewModel()

            viewModel.uiState.test {
                val loaded = expectMostRecentItem() as GoalDetailUiState.Loaded
                assertEquals(85, loaded.detail.summary.progress.percent)

                viewModel.changeStatus(GoalStatus.COMPLETED)
                assertEquals(
                    GoalStatus.COMPLETED,
                    (awaitItem() as GoalDetailUiState.Loaded)
                        .detail.summary.goal.status,
                )
            }
            assertEquals(GoalDetailMessage.Completed("Quỹ khẩn cấp"), viewModel.message.value)
            viewModel.onMessageShown()
            assertEquals(null, viewModel.message.value)

            viewModel.changeStatus(GoalStatus.ACTIVE)
            assertEquals(GoalDetailMessage.Resumed("Quỹ khẩn cấp"), viewModel.message.value)
            viewModel.changeStatus(GoalStatus.PAUSED)
            assertEquals(GoalDetailMessage.Paused("Quỹ khẩn cấp"), viewModel.message.value)
        }

    @Test
    fun deletingAsksThenDeletesAndNamesTheGoal() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.requestDelete()
                assertTrue(viewModel.confirmingDelete.value)
                viewModel.dismissDelete()
                assertEquals(false, viewModel.confirmingDelete.value)

                viewModel.requestDelete()
                viewModel.confirmDelete()
                assertEquals("Quỹ khẩn cấp", viewModel.deletedName.value)
                assertEquals(false, viewModel.confirmingDelete.value)
                assertTrue(goals.goals.isEmpty())
                assertEquals(GoalDetailUiState.Missing, awaitItem())
            }
        }

    /** The screen leaves as soon as the name is set, which ends the view model: the goal must be gone by then. */
    @Test
    fun theNameIsOnlySetOnceTheGoalIsDeleted() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            val gated =
                object : GoalRepository by goals {
                    override suspend fun delete(id: String) {
                        gate.await()
                        goals.delete(id)
                    }
                }
            val viewModel = viewModel(deleteGoal = DeleteGoalUseCase(gated))
            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.requestDelete()
                viewModel.confirmDelete()

                assertEquals(null, viewModel.deletedName.value)
                gate.complete(Unit)
                assertEquals("Quỹ khẩn cấp", viewModel.deletedName.value)
                assertTrue(goals.goals.isEmpty())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun aGoneGoalIsMissing() =
        runTest {
            viewModel("gone").uiState.test {
                assertEquals(GoalDetailUiState.Missing, expectMostRecentItem())
            }
        }

    @Test
    fun aMessageFromTheFormIsShownOnce() {
        val viewModel = viewModel()

        viewModel.show(GoalDetailMessage.Created("Quỹ khẩn cấp"))
        assertEquals(GoalDetailMessage.Created("Quỹ khẩn cấp"), viewModel.message.value)
        viewModel.onMessageShown()
        assertEquals(null, viewModel.message.value)
    }
}

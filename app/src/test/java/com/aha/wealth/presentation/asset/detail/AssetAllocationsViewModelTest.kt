package com.aha.wealth.presentation.asset.detail

import androidx.lifecycle.SavedStateHandle
import com.aha.wealth.core.navigation.AssetRoutes
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.goal.GoalAllocation
import com.aha.wealth.domain.goal.GoalSample
import com.aha.wealth.domain.goal.InMemoryGoalRepository
import com.aha.wealth.domain.goal.ObserveAssetAllocationsUseCase
import com.aha.wealth.domain.goal.allocation.SetAssetAllocationsUseCase
import com.aha.wealth.domain.goal.storedGoal
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AssetAllocationsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val assets = GoalSample.assetRepository()
    private val car = storedGoal(id = "car", name = "Mua xe", month = null)
    private val goals = InMemoryGoalRepository(listOf(GoalSample.emergency, car), GoalSample.emergencyAllocations)

    private fun viewModel(assetId: String = "deposit") =
        AssetAllocationsViewModel(
            SavedStateHandle(mapOf(AssetRoutes.ARG_ID to assetId)),
            ObserveAssetAllocationsUseCase(goals, GoalSample.observeAssets(assets), Dispatchers.Unconfined),
            SetAssetAllocationsUseCase(goals, assets, fixedAssetClock),
        )

    @Test
    fun theSheetStartsFromTheCurrentShares() {
        val viewModel = viewModel()

        viewModel.open(AssetStatus.TRACKED)

        val sheet = viewModel.sheet.value!!
        assertEquals(listOf("emergency" to "60", "car" to ""), sheet.rows.map { it.goal.id to it.percent })
        assertEquals(60, sheet.total)
        assertEquals(
            60,
            viewModel.allocations.value
                ?.shares
                ?.single()
                ?.percent,
        )
    }

    @Test
    fun moreThanOneHundredPercentIsNotSaved() =
        runTest {
            val viewModel = viewModel()
            viewModel.open(AssetStatus.TRACKED)

            viewModel.onPercentChange("car", "70")
            assertTrue(viewModel.sheet.value!!.overLimit)
            viewModel.save()

            assertEquals(130, viewModel.sheet.value?.total)
            assertFalse(viewModel.saved.value)
            assertEquals(GoalSample.emergencyAllocations, goals.allocations())
        }

    @Test
    fun aValidSplitIsSavedAndAnEmptyFieldRemovesItsShare() =
        runTest {
            val viewModel = viewModel()
            viewModel.open(AssetStatus.TRACKED)

            viewModel.onPercentChange("car", "4a0")
            viewModel.onPercentChange("emergency", "")
            viewModel.save()

            assertNull(viewModel.sheet.value)
            assertTrue(viewModel.saved.value)
            assertEquals(
                listOf(GoalAllocation("emergency", "fund", 100), GoalAllocation("car", "deposit", 40)),
                goals.allocations(),
            )
            viewModel.onSavedShown()
            assertFalse(viewModel.saved.value)
        }

    @Test
    fun aStoppedAssetsFieldsDoNotGrow() {
        GoalSample.stopFund(assets)
        val viewModel = viewModel("fund")
        viewModel.open(AssetStatus.STOPPED)

        viewModel.onPercentChange("emergency", "120")
        viewModel.onPercentChange("car", "10")
        assertEquals(
            listOf("100", ""),
            viewModel.sheet.value!!
                .rows
                .map { it.percent },
        )

        viewModel.onPercentChange("emergency", "50")
        assertEquals(
            "50",
            viewModel.sheet.value!!
                .rows
                .first()
                .percent,
        )
    }

    @Test
    fun closingKeepsTheShares() {
        val viewModel = viewModel()
        viewModel.open(AssetStatus.TRACKED)
        viewModel.onPercentChange("car", "10")

        viewModel.close()

        assertNull(viewModel.sheet.value)
    }
}

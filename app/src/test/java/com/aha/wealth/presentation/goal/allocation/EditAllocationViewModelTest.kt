package com.aha.wealth.presentation.goal.allocation

import com.aha.wealth.domain.goal.GoalAllocation
import com.aha.wealth.domain.goal.GoalSample
import com.aha.wealth.domain.goal.allocation.AllocationError
import com.aha.wealth.presentation.goal.GoalDetailMessage
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class EditAllocationViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun theDepositShareIsChangedQuietly() =
        runTest {
            val fixture = AllocationSheetsFixture()
            val viewModel = fixture.edit("emergency")

            viewModel.open("deposit")
            assertEquals("60", viewModel.sheet.value?.percent)
            assertEquals("deposit", viewModel.sheet.value?.assetId)
            viewModel.onPercentChange("50")
            viewModel.save()

            assertNull(viewModel.sheet.value)
            assertNull(viewModel.done.value)
            assertEquals(
                GoalAllocation("emergency", "deposit", 50),
                fixture.goals.allocations().single {
                    it.assetId ==
                        "deposit"
                },
            )
        }

    @Test
    fun moreThanTheOtherGoalsLeaveIsRefused() =
        runTest {
            val viewModel =
                AllocationSheetsFixture(GoalSample.emergencyAllocations + GoalAllocation("car", "deposit", 30))
                    .edit("emergency")

            viewModel.open("deposit")
            viewModel.onPercentChange("80")
            viewModel.save()

            assertEquals(AllocationError.Exceeds(70), viewModel.sheet.value?.error)
            viewModel.onPercentChange("abc")
            assertEquals("", viewModel.sheet.value?.percent)
            viewModel.save()
            assertEquals(AllocationError.NotWhole, viewModel.sheet.value?.error)
        }

    @Test
    fun aStoppedAssetOnlyShrinksAndCanBeRemoved() =
        runTest {
            val fixture = AllocationSheetsFixture(listOf(GoalAllocation("car", "fund", 30)))
            GoalSample.stopFund(fixture.assets)
            val viewModel = fixture.edit("car")

            viewModel.open("fund")
            viewModel.onPercentChange("40")
            viewModel.save()
            assertEquals(AllocationError.StoppedCannotGrow, viewModel.sheet.value?.error)

            viewModel.remove()
            assertNull(viewModel.sheet.value)
            assertEquals(GoalDetailMessage.Unallocated, viewModel.done.value)
            assertEquals(emptyList<GoalAllocation>(), fixture.goals.allocations())
        }

    @Test
    fun anAssetTheGoalDoesNotHoldOpensNothing() =
        runTest {
            val viewModel = AllocationSheetsFixture().edit("emergency")

            viewModel.open("fpt")

            assertNull(viewModel.sheet.value)
        }
}

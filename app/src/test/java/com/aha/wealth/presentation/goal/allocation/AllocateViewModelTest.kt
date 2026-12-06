package com.aha.wealth.presentation.goal.allocation

import com.aha.wealth.domain.goal.GoalAllocation
import com.aha.wealth.domain.goal.allocation.AllocationError
import com.aha.wealth.presentation.goal.GoalDetailMessage
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class AllocateViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun theEmergencyFundTakesEnoughFptToCoverWhatIsMissing() =
        runTest {
            val fixture = AllocationSheetsFixture()
            val viewModel = fixture.allocate("emergency")

            viewModel.open()
            assertEquals(
                listOf("fpt"),
                viewModel.choices.value
                    ?.candidates
                    ?.map { it.asset.assetId },
            )
            viewModel.select("fpt")
            // min(100, ⌈30.000.000 ÷ 85.000.000 × 100⌉) = 36
            assertEquals("36", viewModel.sheet.value?.percent)
            viewModel.save()

            assertNull(viewModel.sheet.value)
            assertEquals(GoalDetailMessage.Allocated(36, "FPT", "Quỹ khẩn cấp"), viewModel.done.value)
            assertEquals(GoalAllocation("emergency", "fpt", 36), fixture.goals.allocations().last())
            viewModel.onDoneHandled()
            assertNull(viewModel.done.value)
        }

    @Test
    fun aNewGoalCannotTakeMoreThanTheOtherGoalsLeave() =
        runTest {
            val viewModel = AllocationSheetsFixture().allocate("car")

            viewModel.open()
            viewModel.select("deposit")
            assertEquals("40", viewModel.sheet.value?.percent)
            viewModel.onPercentChange("50")
            viewModel.save()

            assertEquals(AllocationError.Exceeds(40), viewModel.sheet.value?.error)
            assertNull(viewModel.done.value)
        }

    @Test
    fun savingNeedsAnAssetAndAWholePercent() =
        runTest {
            val viewModel = AllocationSheetsFixture().allocate("car")

            viewModel.open()
            viewModel.save()
            assertEquals(true, viewModel.sheet.value?.assetMissing)

            viewModel.select("fpt")
            assertEquals(false, viewModel.sheet.value?.assetMissing)
            viewModel.onPercentChange("1,5")
            assertEquals("15", viewModel.sheet.value?.percent)
            viewModel.onPercentChange("0")
            viewModel.save()
            assertEquals(AllocationError.NotWhole, viewModel.sheet.value?.error)
            viewModel.onPercentChange("")
            assertNull(viewModel.sheet.value?.error)
        }

    @Test
    fun aGoalWithEnoughGetsNoSuggestion() =
        runTest {
            val viewModel =
                AllocationSheetsFixture(
                    listOf(GoalAllocation("emergency", "deposit", 100)),
                ).allocate("emergency")

            viewModel.open()
            viewModel.select("fpt")

            assertEquals("", viewModel.sheet.value?.percent)
        }

    @Test
    fun closingLeavesWithoutSaving() =
        runTest {
            val fixture = AllocationSheetsFixture()
            val viewModel = fixture.allocate("emergency")

            viewModel.open()
            viewModel.select("fpt")
            viewModel.close()

            assertNull(viewModel.sheet.value)
            assertEquals(2, fixture.goals.allocations().size)
        }
}

package com.aha.wealth.presentation.goal.form

import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.sequentialIds
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.goal.CreateGoalUseCase
import com.aha.wealth.domain.goal.GoalError
import com.aha.wealth.domain.goal.GoalInput
import com.aha.wealth.domain.goal.InMemoryGoalRepository
import com.aha.wealth.domain.goal.UpdateGoalUseCase
import com.aha.wealth.domain.goal.storedGoal
import com.aha.wealth.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import java.time.YearMonth

class GoalFormViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun viewModel(goals: InMemoryGoalRepository = InMemoryGoalRepository()) =
        GoalFormViewModel(
            goals,
            CreateGoalUseCase(goals, sequentialIds(), fixedAssetClock, testZone),
            UpdateGoalUseCase(goals, fixedAssetClock, testZone),
            fixedAssetClock,
            testZone,
        )

    @Test
    fun aNewGoalIsCreatedAndItsNameReported() {
        val goals = InMemoryGoalRepository()
        val viewModel = viewModel(goals)

        viewModel.openCreate()
        viewModel.onNameChange("  Quỹ   khẩn cấp ")
        viewModel.onTargetChange("200.000.000")
        viewModel.onMonthChange(YearMonth.of(2027, 6))
        assertEquals(
            "200000000",
            viewModel.form.value
                ?.draft
                ?.targetAmount,
        )
        viewModel.save()

        assertNull(viewModel.form.value)
        assertEquals(GoalFormSaved.Created("id-1", "Quỹ khẩn cấp"), viewModel.saved.value)
        assertEquals(BigDecimal("200000000"), goals.goals.single().targetAmount)
        viewModel.onSavedHandled()
        assertNull(viewModel.saved.value)
    }

    @Test
    fun errorsShowOnSaveThenFollowTheTyping() {
        val viewModel = viewModel(InMemoryGoalRepository(listOf(storedGoal())))

        viewModel.openCreate()
        viewModel.onNameChange("quỹ khẩn cấp")
        assertEquals(emptySet<GoalError>(), viewModel.form.value?.errors)
        viewModel.save()
        assertEquals(setOf(GoalError.NameTaken, GoalError.TargetInvalid), viewModel.form.value?.errors)

        // The clash stays while the name is the same; the amount error leaves as soon as it is fixed.
        viewModel.onTargetChange("5")
        assertEquals(setOf(GoalError.NameTaken), viewModel.form.value?.errors)
        viewModel.onNameChange("Mua xe")
        assertEquals(emptySet<GoalError>(), viewModel.form.value?.errors)
        viewModel.onNameChange("")
        assertEquals(setOf(GoalError.NameEmpty), viewModel.form.value?.errors)
    }

    @Test
    fun aPassedDeadlineIsRefusedByTheDomain() {
        val viewModel = viewModel()

        viewModel.openCreate()
        viewModel.onNameChange("Mua xe")
        viewModel.onTargetChange("1")
        viewModel.onMonthChange(YearMonth.of(2026, 11))
        viewModel.save()

        assertEquals(setOf(GoalError.MonthInPast), viewModel.form.value?.errors)
        assertNull(viewModel.saved.value)
    }

    @Test
    fun editingStartsFromTheStoredGoalAndKeepsAPassedDeadline() {
        val goals = InMemoryGoalRepository(listOf(storedGoal(month = YearMonth.of(2026, 10))))
        val viewModel = viewModel(goals)

        viewModel.openEdit("emergency")
        val form = viewModel.form.value!!
        assertTrue(form.isEdit)
        assertFalse(form.isDirty)
        assertEquals(GoalInput("Quỹ khẩn cấp", "200000000", YearMonth.of(2026, 10), ""), form.draft)

        viewModel.onTargetChange("250000000")
        viewModel.save()

        assertEquals(GoalFormSaved.Edited, viewModel.saved.value)
        val goal = goals.goals.single()
        assertEquals(BigDecimal("250000000"), goal.targetAmount)
        assertEquals(YearMonth.of(2026, 10), goal.targetMonth)
    }

    @Test
    fun aMissingGoalOpensNoForm() {
        val viewModel = viewModel()

        viewModel.openEdit("gone")

        assertNull(viewModel.form.value)
    }

    @Test
    fun closingAfterChangesAsksFirst() {
        val viewModel = viewModel()

        viewModel.openCreate()
        viewModel.requestClose()
        assertNull(viewModel.form.value)

        viewModel.openCreate()
        viewModel.onDescriptionChange("Sáu tháng chi tiêu")
        viewModel.requestClose()
        assertEquals(true, viewModel.form.value?.showDiscard)
        viewModel.dismissDiscard()
        assertEquals(false, viewModel.form.value?.showDiscard)
        viewModel.requestClose()
        viewModel.confirmDiscard()
        assertNull(viewModel.form.value)
    }
}

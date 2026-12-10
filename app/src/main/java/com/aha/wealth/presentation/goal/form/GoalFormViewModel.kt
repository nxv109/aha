package com.aha.wealth.presentation.goal.form

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.NameNormalizer
import com.aha.wealth.domain.goal.CreateGoalUseCase
import com.aha.wealth.domain.goal.GoalInput
import com.aha.wealth.domain.goal.GoalRepository
import com.aha.wealth.domain.goal.GoalResult
import com.aha.wealth.domain.goal.UpdateGoalUseCase
import com.aha.wealth.presentation.asset.detail.amountDigits
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject

/** G-S3: creates a goal from G-S1 or edits one from G-S2. */
@HiltViewModel
class GoalFormViewModel @Inject constructor(
    private val goals: GoalRepository,
    private val createGoal: CreateGoalUseCase,
    private val updateGoal: UpdateGoalUseCase,
    private val clock: Clock,
    private val zoneId: ZoneId,
) : ViewModel() {
    private val _form = MutableStateFlow<GoalFormState?>(null)
    val form: StateFlow<GoalFormState?> = _form.asStateFlow()

    private val _saved = MutableStateFlow<GoalFormSaved?>(null)
    val saved: StateFlow<GoalFormSaved?> = _saved.asStateFlow()

    fun openCreate() {
        val empty = GoalInput(name = "", targetAmount = "", targetMonth = null, description = "")
        _form.value = GoalFormState(GoalFormMode.Create, empty, empty, today())
    }

    fun openEdit(goalId: String) {
        viewModelScope.launch {
            val goal = goals.get(goalId) ?: return@launch
            val input =
                GoalInput(
                    name = goal.name,
                    targetAmount = goal.targetAmount.toPlainString(),
                    targetMonth = goal.targetMonth,
                    description = goal.description.orEmpty(),
                )
            _form.value = GoalFormState(GoalFormMode.Edit(goalId, goal.targetMonth), input, input, today())
        }
    }

    fun onNameChange(text: String) = edit { copy(name = text) }

    /** M1: the target is a whole amount, so only digits are kept. */
    fun onTargetChange(text: String) = edit { copy(targetAmount = text.amountDigits()) }

    fun onMonthChange(month: YearMonth?) = edit { copy(targetMonth = month) }

    fun onDescriptionChange(text: String) = edit { copy(description = text) }

    fun save() {
        val state = _form.value ?: return
        val mode = state.mode
        viewModelScope.launch {
            val result =
                when (mode) {
                    GoalFormMode.Create -> createGoal(state.draft)
                    is GoalFormMode.Edit -> updateGoal(mode.goalId, state.draft)
                }
            when (result) {
                is GoalResult.Saved -> {
                    _form.value = null
                    _saved.value =
                        when (mode) {
                            GoalFormMode.Create -> {
                                GoalFormSaved.Created(result.id, NameNormalizer.displayName(state.draft.name))
                            }

                            is GoalFormMode.Edit -> {
                                GoalFormSaved.Edited
                            }
                        }
                }

                is GoalResult.Invalid -> {
                    _form.update { it?.copy(errors = result.errors, attempted = true) }
                }

                // Deleted elsewhere while the form was open: nothing left to edit.
                GoalResult.Missing -> {
                    _form.value = null
                }
            }
        }
    }

    fun requestClose() {
        val state = _form.value ?: return
        _form.value = if (state.isDirty) state.copy(showDiscard = true) else null
    }

    fun confirmDiscard() {
        _form.value = null
    }

    fun dismissDiscard() = _form.update { it?.copy(showDiscard = false) }

    fun onSavedHandled() {
        _saved.value = null
    }

    private fun edit(change: GoalInput.() -> GoalInput) = _form.update { it?.withDraft(it.draft.change()) }

    private fun today(): LocalDate = Instant.ofEpochMilli(clock.nowMillis()).atZone(zoneId).toLocalDate()
}

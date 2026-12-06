package com.aha.wealth.presentation.goal.allocation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.navigation.GoalRoutes
import com.aha.wealth.domain.goal.AllocationChoices
import com.aha.wealth.domain.goal.ObserveAllocationChoicesUseCase
import com.aha.wealth.domain.goal.allocation.AllocationError
import com.aha.wealth.domain.goal.allocation.AllocationResult
import com.aha.wealth.domain.goal.allocation.AllocationRules
import com.aha.wealth.domain.goal.allocation.UpdateAllocationUseCase
import com.aha.wealth.presentation.goal.GoalDetailMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** G-S5 while it is open, for one asset of the goal. */
data class EditAllocationState(
    val assetId: String,
    val percent: String,
    val error: AllocationError? = null,
)

/** G-S5: changes or removes the goal's share of one asset, whatever the goal's status (M6). */
@HiltViewModel
class EditAllocationViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeChoices: ObserveAllocationChoicesUseCase,
    private val updateAllocation: UpdateAllocationUseCase,
) : ViewModel() {
    private val goalId: String = checkNotNull(savedStateHandle[GoalRoutes.ARG_ID])

    val choices: StateFlow<AllocationChoices?> =
        observeChoices(goalId).stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _sheet = MutableStateFlow<EditAllocationState?>(null)
    val sheet: StateFlow<EditAllocationState?> = _sheet.asStateFlow()

    private val _done = MutableStateFlow<GoalDetailMessage?>(null)

    /** "Đã gỡ phân bổ" once the sheet closes after removing; a plain save closes quietly. */
    val done: StateFlow<GoalDetailMessage?> = _done.asStateFlow()

    fun open(assetId: String) {
        val percent =
            choices.value
                ?.of(assetId)
                ?.asset
                ?.percent
                ?.takeIf { it > 0 } ?: return
        _sheet.value = EditAllocationState(assetId, percent.toString())
    }

    fun onPercentChange(text: String) = _sheet.update { it?.copy(percent = text.percentDigits(), error = null) }

    fun save() {
        val state = _sheet.value ?: return
        val percent =
            AllocationRules.parsePercent(state.percent)
                ?: return _sheet.update { it?.copy(error = AllocationError.NotWhole) }
        viewModelScope.launch {
            when (val result = updateAllocation(goalId, state.assetId, percent)) {
                is AllocationResult.Invalid -> _sheet.update { it?.copy(error = result.error) }
                else -> _sheet.value = null
            }
        }
    }

    fun remove() {
        val state = _sheet.value ?: return
        viewModelScope.launch {
            val result = updateAllocation.remove(goalId, state.assetId)
            _sheet.value = null
            if (result == AllocationResult.Saved) _done.value = GoalDetailMessage.Unallocated
        }
    }

    fun close() {
        _sheet.value = null
    }

    fun onDoneHandled() {
        _done.value = null
    }
}

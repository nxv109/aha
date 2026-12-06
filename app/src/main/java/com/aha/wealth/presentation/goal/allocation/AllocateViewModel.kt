package com.aha.wealth.presentation.goal.allocation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.navigation.GoalRoutes
import com.aha.wealth.domain.goal.AllocationChoices
import com.aha.wealth.domain.goal.ObserveAllocationChoicesUseCase
import com.aha.wealth.domain.goal.allocation.AllocateUseCase
import com.aha.wealth.domain.goal.allocation.AllocationError
import com.aha.wealth.domain.goal.allocation.AllocationResult
import com.aha.wealth.domain.goal.allocation.AllocationRules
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

/** G-S4 while it is open. [assetMissing] is "Chọn một tài sản." after saving with nothing picked. */
data class AllocateSheetState(
    val selectedId: String? = null,
    val percent: String = "",
    val assetMissing: Boolean = false,
    val error: AllocationError? = null,
)

/** G-S4: gives part of one more asset to the goal G-S2 shows. */
@HiltViewModel
class AllocateViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeChoices: ObserveAllocationChoicesUseCase,
    private val allocate: AllocateUseCase,
) : ViewModel() {
    private val goalId: String = checkNotNull(savedStateHandle[GoalRoutes.ARG_ID])

    val choices: StateFlow<AllocationChoices?> =
        observeChoices(goalId).stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _sheet = MutableStateFlow<AllocateSheetState?>(null)
    val sheet: StateFlow<AllocateSheetState?> = _sheet.asStateFlow()

    private val _done = MutableStateFlow<GoalDetailMessage?>(null)

    /** The snackbar G-S2 shows once the sheet closes after a save. */
    val done: StateFlow<GoalDetailMessage?> = _done.asStateFlow()

    fun open() {
        _sheet.value = AllocateSheetState()
    }

    /** Picking an asset fills in enough to cover what the goal lacks, within what is left (empty once it has enough). */
    fun select(assetId: String) {
        val choices = choices.value ?: return
        val choice = choices.of(assetId) ?: return
        val suggested = AllocationRules.suggestedPercent(choice.free, choices.missing, choice.asset.currentValue)
        _sheet.update {
            it?.copy(
                selectedId = assetId,
                percent = suggested?.toString().orEmpty(),
                assetMissing = false,
                error = null,
            )
        }
    }

    fun onPercentChange(text: String) = _sheet.update { it?.copy(percent = text.percentDigits(), error = null) }

    fun save() {
        val state = _sheet.value ?: return
        val assetId = state.selectedId ?: return _sheet.update { it?.copy(assetMissing = true) }
        val percent =
            AllocationRules.parsePercent(state.percent)
                ?: return _sheet.update { it?.copy(error = AllocationError.NotWhole) }
        viewModelScope.launch {
            when (val result = allocate(goalId, assetId, percent)) {
                AllocationResult.Saved -> {
                    val choices = choices.value
                    _sheet.value = null
                    _done.value =
                        GoalDetailMessage.Allocated(
                            percent,
                            choices
                                ?.of(assetId)
                                ?.asset
                                ?.name
                                .orEmpty(),
                            choices?.goal?.name.orEmpty(),
                        )
                }

                is AllocationResult.Invalid -> {
                    // A goal no longer active takes nothing new: the sheet has nothing left to do.
                    if (result.error == AllocationError.GoalNotActive) {
                        _sheet.value = null
                    } else {
                        _sheet.update { it?.copy(error = result.error) }
                    }
                }

                // The goal or the asset is gone.
                AllocationResult.Missing -> {
                    _sheet.value = null
                }
            }
        }
    }

    fun close() {
        _sheet.value = null
    }

    fun onDoneHandled() {
        _done.value = null
    }
}

/** A percent is at most three digits. */
internal fun String.percentDigits(): String = filter(Char::isDigit).take(3)

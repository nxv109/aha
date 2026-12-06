package com.aha.wealth.presentation.asset.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.navigation.AssetRoutes
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.goal.AssetAllocations
import com.aha.wealth.domain.goal.Goal
import com.aha.wealth.domain.goal.ObserveAssetAllocationsUseCase
import com.aha.wealth.domain.goal.allocation.AllocationError
import com.aha.wealth.domain.goal.allocation.AllocationResult
import com.aha.wealth.domain.goal.allocation.AllocationRules
import com.aha.wealth.domain.goal.allocation.SetAssetAllocationsUseCase
import com.aha.wealth.presentation.goal.allocation.percentDigits
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** One goal's field on G-S6: [percent] as typed (empty is 0), [current] its stored share. */
data class AssetAllocationRow(
    val goal: Goal,
    val percent: String,
    val current: Int,
)

/** G-S6 while it is open. */
data class AssetAllocationsSheetState(
    val rows: List<AssetAllocationRow>,
    val stopped: Boolean,
    val error: AllocationError? = null,
) {
    val total: Int get() = rows.sumOf { it.percent.toIntOrNull() ?: 0 }

    val overLimit: Boolean get() = total > AllocationRules.MAX_PERCENT
}

/** S7's allocation card and G-S6: how the asset S7 shows is split between goals. */
@HiltViewModel
class AssetAllocationsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeAllocations: ObserveAssetAllocationsUseCase,
    private val setAllocations: SetAssetAllocationsUseCase,
) : ViewModel() {
    private val assetId: String = checkNotNull(savedStateHandle[AssetRoutes.ARG_ID])

    val allocations: StateFlow<AssetAllocations?> =
        observeAllocations(assetId).stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _sheet = MutableStateFlow<AssetAllocationsSheetState?>(null)
    val sheet: StateFlow<AssetAllocationsSheetState?> = _sheet.asStateFlow()

    private val _saved = MutableStateFlow(false)

    /** "Đã lưu phân bổ" on S7, once. */
    val saved: StateFlow<Boolean> = _saved.asStateFlow()

    fun open(status: AssetStatus) {
        val allocations = allocations.value ?: return
        val shares = allocations.shares.associate { it.goal.id to it.percent }
        val rows =
            allocations.editableGoals.map { goal ->
                val current = shares[goal.id] ?: 0
                AssetAllocationRow(goal, if (current > 0) current.toString() else "", current)
            }
        _sheet.value = AssetAllocationsSheetState(rows, stopped = status == AssetStatus.STOPPED)
    }

    /** M6: on a stopped asset a field takes no number above the goal's stored share. */
    fun onPercentChange(
        goalId: String,
        text: String,
    ) = _sheet.update { state ->
        state?.copy(
            rows =
                state.rows.map { row ->
                    val digits = text.percentDigits()
                    val grows = state.stopped && (digits.toIntOrNull() ?: 0) > row.current
                    if (row.goal.id == goalId && !grows) row.copy(percent = digits) else row
                },
            error = null,
        )
    }

    fun save() {
        val state = _sheet.value ?: return
        if (state.overLimit) return
        val percents = state.rows.associate { it.goal.id to (it.percent.toIntOrNull() ?: 0) }
        viewModelScope.launch {
            when (val result = setAllocations(assetId, percents)) {
                AllocationResult.Saved -> {
                    _sheet.value = null
                    _saved.value = true
                }

                is AllocationResult.Invalid -> {
                    _sheet.update { it?.copy(error = result.error) }
                }

                // A goal or the asset is gone; S7 shows what is stored now.
                AllocationResult.Missing -> {
                    _sheet.value = null
                }
            }
        }
    }

    fun close() {
        _sheet.value = null
    }

    fun onSavedShown() {
        _saved.value = false
    }
}

package com.aha.wealth.presentation.settings.stale

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.domain.stale.ObserveStaleThresholdsUseCase
import com.aha.wealth.domain.stale.ResetStaleThresholdsUseCase
import com.aha.wealth.domain.stale.SetStaleThresholdUseCase
import com.aha.wealth.domain.stale.StaleThreshold
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StaleThresholdsUiState(
    val isLoading: Boolean = true,
    val thresholds: List<StaleThreshold> = emptyList(),
)

sealed interface StaleThresholdsDialog {
    /** S5: the six values for one group. */
    data class Pick(
        val threshold: StaleThreshold,
    ) : StaleThresholdsDialog

    /** S6 asks before every group goes back to its default. */
    data object ConfirmReset : StaleThresholdsDialog
}

/** S-T1 of F-008: one threshold per active group, its picker and "Đặt lại mặc định". */
@HiltViewModel
class StaleThresholdsViewModel @Inject constructor(
    observeThresholds: ObserveStaleThresholdsUseCase,
    private val setThreshold: SetStaleThresholdUseCase,
    private val resetThresholds: ResetStaleThresholdsUseCase,
) : ViewModel() {
    val uiState: StateFlow<StaleThresholdsUiState> =
        observeThresholds()
            .map { StaleThresholdsUiState(isLoading = false, thresholds = it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StaleThresholdsUiState())

    private val _dialog = MutableStateFlow<StaleThresholdsDialog?>(null)
    val dialog: StateFlow<StaleThresholdsDialog?> = _dialog.asStateFlow()

    private val _resetDone = MutableStateFlow(false)

    /** True until the snackbar "Đã đặt lại ngưỡng mặc định" has been shown. */
    val resetDone: StateFlow<Boolean> = _resetDone.asStateFlow()

    fun open(categoryId: String) {
        uiState.value.thresholds
            .firstOrNull { it.category.id == categoryId }
            ?.let { _dialog.value = StaleThresholdsDialog.Pick(it) }
    }

    fun save(
        categoryId: String,
        days: Int,
    ) {
        _dialog.value = null
        viewModelScope.launch { setThreshold(categoryId, days) }
    }

    fun requestReset() {
        _dialog.value = StaleThresholdsDialog.ConfirmReset
    }

    fun confirmReset() {
        _dialog.value = null
        viewModelScope.launch {
            resetThresholds()
            _resetDone.value = true
        }
    }

    fun dismissDialog() {
        _dialog.value = null
    }

    fun onMessageShown() {
        _resetDone.value = false
    }
}

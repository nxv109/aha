package com.aha.wealth.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.domain.dashboard.Dashboard
import com.aha.wealth.domain.dashboard.ObserveDashboardUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface DashboardUiState {
    /** The first numbers have not come yet: S0 shows nothing, so the empty state never flashes. */
    data object Loading : DashboardUiState

    data class Empty(
        val stoppedOnly: Boolean,
    ) : DashboardUiState

    data class Content(
        val dashboard: Dashboard,
    ) : DashboardUiState
}

@HiltViewModel
class DashboardViewModel @Inject constructor(
    observeDashboard: ObserveDashboardUseCase,
) : ViewModel() {
    val uiState: StateFlow<DashboardUiState> =
        observeDashboard()
            .map { if (it.isEmpty) DashboardUiState.Empty(it.hasStoppedOnly) else DashboardUiState.Content(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState.Loading)
}

package com.aha.wealth.presentation.goal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.domain.goal.GoalsOverview
import com.aha.wealth.domain.goal.ObserveGoalsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface GoalsUiState {
    data object Loading : GoalsUiState

    data class Content(
        val overview: GoalsOverview,
    ) : GoalsUiState
}

@HiltViewModel
class GoalsViewModel @Inject constructor(
    observeGoals: ObserveGoalsUseCase,
) : ViewModel() {
    val uiState: StateFlow<GoalsUiState> =
        observeGoals()
            .map<_, GoalsUiState> { GoalsUiState.Content(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GoalsUiState.Loading)
}

package com.aha.wealth.presentation.platform.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.navigation.PlatformRoutes
import com.aha.wealth.domain.platform.ObservePlatformDetailUseCase
import com.aha.wealth.domain.platform.PlatformListItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface PlatformDetailUiState {
    data object Loading : PlatformDetailUiState

    data object Missing : PlatformDetailUiState

    data class Loaded(
        val item: PlatformListItem,
    ) : PlatformDetailUiState
}

@HiltViewModel
class PlatformDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observePlatformDetail: ObservePlatformDetailUseCase,
) : ViewModel() {
    private val platformId: String = checkNotNull(savedStateHandle[PlatformRoutes.ARG_ID])

    val uiState: StateFlow<PlatformDetailUiState> =
        observePlatformDetail(platformId)
            .map { item -> item?.let(PlatformDetailUiState::Loaded) ?: PlatformDetailUiState.Missing }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlatformDetailUiState.Loading)
}

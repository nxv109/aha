package com.aha.wealth.presentation.asset.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.navigation.AssetRoutes
import com.aha.wealth.domain.asset.AssetDetail
import com.aha.wealth.domain.asset.ObserveAssetDetailUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface AssetDetailUiState {
    data object Loading : AssetDetailUiState

    data object Missing : AssetDetailUiState

    data class Loaded(
        val detail: AssetDetail,
    ) : AssetDetailUiState
}

@HiltViewModel
class AssetDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeAssetDetail: ObserveAssetDetailUseCase,
) : ViewModel() {
    private val assetId: String = checkNotNull(savedStateHandle[AssetRoutes.ARG_ID])

    val uiState: StateFlow<AssetDetailUiState> =
        observeAssetDetail(assetId)
            .map { detail -> detail?.let(AssetDetailUiState::Loaded) ?: AssetDetailUiState.Missing }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AssetDetailUiState.Loading)
}

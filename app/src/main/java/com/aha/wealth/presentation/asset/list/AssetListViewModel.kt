package com.aha.wealth.presentation.asset.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.domain.asset.AssetOverview
import com.aha.wealth.domain.asset.ObserveAssetsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

data class AssetListUiState(
    val overview: AssetOverview? = null,
    val stoppedExpanded: Boolean = false,
)

@HiltViewModel
class AssetListViewModel @Inject constructor(
    observeAssets: ObserveAssetsUseCase,
) : ViewModel() {
    private val stoppedExpanded = MutableStateFlow(false)

    val uiState: StateFlow<AssetListUiState> =
        combine(observeAssets(), stoppedExpanded) { overview, expanded ->
            AssetListUiState(overview, expanded)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AssetListUiState())

    fun toggleStopped() {
        stoppedExpanded.update { !it }
    }
}

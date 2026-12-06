package com.aha.wealth.presentation.platform.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.navigation.PlatformRoutes
import com.aha.wealth.domain.asset.AssetOverview
import com.aha.wealth.domain.asset.ObserveAssetsUseCase
import com.aha.wealth.domain.platform.ArchivePlatformUseCase
import com.aha.wealth.domain.platform.DeletePlatformUseCase
import com.aha.wealth.domain.platform.ObservePlatformDetailUseCase
import com.aha.wealth.domain.platform.PlatformActionResult
import com.aha.wealth.domain.platform.PlatformDetail
import com.aha.wealth.domain.platform.RestorePlatformUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface PlatformDetailUiState {
    data object Loading : PlatformDetailUiState

    data object Missing : PlatformDetailUiState

    data class Loaded(
        val detail: PlatformDetail,
        /** The assets on this platform; null until they are read. */
        val assets: AssetOverview? = null,
    ) : PlatformDetailUiState
}

sealed interface PlatformDetailDialog {
    data object ConfirmArchive : PlatformDetailDialog

    data object ConfirmDelete : PlatformDetailDialog

    data class ArchiveBlocked(
        val activeAssetCount: Int,
    ) : PlatformDetailDialog
}

@HiltViewModel
class PlatformDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observePlatformDetail: ObservePlatformDetailUseCase,
    observeAssets: ObserveAssetsUseCase,
    private val archivePlatform: ArchivePlatformUseCase,
    private val restorePlatform: RestorePlatformUseCase,
    private val deletePlatform: DeletePlatformUseCase,
) : ViewModel() {
    private val platformId: String = checkNotNull(savedStateHandle[PlatformRoutes.ARG_ID])

    val uiState: StateFlow<PlatformDetailUiState> =
        combine(observePlatformDetail(platformId), observeAssets(platformId)) { detail, assets ->
            detail?.let { PlatformDetailUiState.Loaded(it, assets) } ?: PlatformDetailUiState.Missing
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlatformDetailUiState.Loading)

    private val _dialog = MutableStateFlow<PlatformDetailDialog?>(null)
    val dialog: StateFlow<PlatformDetailDialog?> = _dialog.asStateFlow()

    private val _stoppedExpanded = MutableStateFlow(false)
    val stoppedExpanded: StateFlow<Boolean> = _stoppedExpanded.asStateFlow()

    private val _exitRequested = MutableStateFlow(false)
    val exitRequested: StateFlow<Boolean> = _exitRequested.asStateFlow()

    fun requestArchive() {
        val detail = (uiState.value as? PlatformDetailUiState.Loaded)?.detail ?: return
        _dialog.value =
            if (detail.activeAssetCount > 0) {
                PlatformDetailDialog.ArchiveBlocked(detail.activeAssetCount)
            } else {
                PlatformDetailDialog.ConfirmArchive
            }
    }

    fun confirmArchive() {
        _dialog.value = null
        viewModelScope.launch { onResult(archivePlatform(platformId)) }
    }

    fun restore() {
        viewModelScope.launch { onResult(restorePlatform(platformId)) }
    }

    fun requestDelete() {
        _dialog.value = PlatformDetailDialog.ConfirmDelete
    }

    fun confirmDelete() {
        _dialog.value = null
        viewModelScope.launch {
            val result = deletePlatform(platformId)
            if (result == PlatformActionResult.Done) _exitRequested.value = true else onResult(result)
        }
    }

    fun toggleStopped() {
        _stoppedExpanded.value = !_stoppedExpanded.value
    }

    fun dismissDialog() {
        _dialog.value = null
    }

    private fun onResult(result: PlatformActionResult) {
        when (result) {
            is PlatformActionResult.ActiveAssetsRemain -> {
                _dialog.value = PlatformDetailDialog.ArchiveBlocked(result.count)
            }

            PlatformActionResult.NotFound -> {
                _exitRequested.value = true
            }

            PlatformActionResult.Done, PlatformActionResult.HasAssetHistory -> {
                Unit
            }
        }
    }
}

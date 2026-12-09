package com.aha.wealth.presentation.settings.csvexport

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.domain.csvexport.ExportCsvUseCase
import com.aha.wealth.domain.csvexport.ExportResult
import com.aha.wealth.domain.lock.ExternalFlowGuard
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ExportCsvUiState(
    /** E-S1 is open and says the export writes this many files; null when it is closed. */
    val confirmFiles: Int? = null,
    val isExporting: Boolean = false,
)

sealed interface ExportCsvEvent {
    data object OpenFolder : ExportCsvEvent

    data class Exported(
        val files: Int,
    ) : ExportCsvEvent

    data object Failed : ExportCsvEvent
}

/** E-S1 of F-020: confirm with the warning (C10), pick a folder, write the files (C9). */
@HiltViewModel
class ExportCsvViewModel
    @Inject
    constructor(
        private val export: ExportCsvUseCase,
        private val externalFlow: ExternalFlowGuard,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(ExportCsvUiState())
        val uiState: StateFlow<ExportCsvUiState> = _uiState.asStateFlow()

        private val _events = Channel<ExportCsvEvent>(Channel.BUFFERED)
        val events: Flow<ExportCsvEvent> = _events.receiveAsFlow()

        /** C10: always ask first, with the warning; the count is known before the folder is picked. */
        fun start() {
            if (_uiState.value.isExporting) return
            viewModelScope.launch { _uiState.update { it.copy(confirmFiles = export.fileCount()) } }
        }

        fun cancel() = _uiState.update { it.copy(confirmFiles = null) }

        /** C11: the folder picker leaves the app, so the lock (L6) must not fire while it is open. */
        fun chooseFolder() {
            _uiState.update { it.copy(confirmFiles = null) }
            externalFlow.begin()
            _events.trySend(ExportCsvEvent.OpenFolder)
        }

        fun onFolderPicked(ref: String?) {
            externalFlow.end()
            if (ref == null) return
            _uiState.update { it.copy(isExporting = true) }
            viewModelScope.launch {
                val event =
                    when (val result = export(ref)) {
                        is ExportResult.Written -> ExportCsvEvent.Exported(result.files)
                        ExportResult.Failed -> ExportCsvEvent.Failed
                    }
                _uiState.update { it.copy(isExporting = false) }
                _events.send(event)
            }
        }
    }

package com.aha.wealth.presentation.csvimport

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.domain.csvimport.CommitImportUseCase
import com.aha.wealth.domain.csvimport.CsvDocuments
import com.aha.wealth.domain.csvimport.FileError
import com.aha.wealth.domain.csvimport.ImportPreview
import com.aha.wealth.domain.csvimport.PreviewImportUseCase
import com.aha.wealth.domain.lock.ExternalFlowGuard
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** I-S1 shows the steps; I-S2 the preview of the picked file. */
sealed interface ImportStep {
    data object Guide : ImportStep

    data class Preview(
        val fileName: String,
        val preview: ImportPreview.Rows,
    ) : ImportStep
}

data class ImportCsvUiState(
    val step: ImportStep = ImportStep.Guide,
    /** C1: the whole file could not be used; shown as a dialog over the current step. */
    val fileError: FileError? = null,
    /** Reading, checking or saving: the screen shows progress and takes no taps (C11). */
    val isBusy: Boolean = false,
)

sealed interface ImportCsvEvent {
    data object OpenFile : ImportCsvEvent

    data object SaveTemplate : ImportCsvEvent

    data object TemplateSaved : ImportCsvEvent

    data object TemplateFailed : ImportCsvEvent

    data class Imported(
        val count: Int,
    ) : ImportCsvEvent

    data object ImportFailed : ImportCsvEvent
}

@HiltViewModel
class ImportCsvViewModel
    @Inject
    constructor(
        private val documents: CsvDocuments,
        private val preview: PreviewImportUseCase,
        private val commit: CommitImportUseCase,
        private val externalFlow: ExternalFlowGuard,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(ImportCsvUiState())
        val uiState: StateFlow<ImportCsvUiState> = _uiState.asStateFlow()

        private val _events = Channel<ImportCsvEvent>(Channel.BUFFERED)
        val events: Flow<ImportCsvEvent> = _events.receiveAsFlow()

        /** C11: the picker leaves the app, so the lock (L6) must not fire while it is open. */
        fun pickFile() {
            if (_uiState.value.isBusy) return
            _uiState.update { it.copy(fileError = null) }
            externalFlow.begin()
            _events.trySend(ImportCsvEvent.OpenFile)
        }

        fun onFilePicked(ref: String?) {
            externalFlow.end()
            if (ref == null) return
            busy {
                when (val result = preview(documents.read(ref))) {
                    is ImportPreview.Failed -> {
                        _uiState.update { it.copy(fileError = result.error) }
                    }

                    is ImportPreview.Rows -> {
                        val name = documents.displayName(ref).orEmpty()
                        _uiState.update { it.copy(step = ImportStep.Preview(name, result)) }
                    }
                }
            }
        }

        fun saveTemplate() {
            if (_uiState.value.isBusy) return
            externalFlow.begin()
            _events.trySend(ImportCsvEvent.SaveTemplate)
        }

        fun onTemplateTarget(ref: String?) {
            externalFlow.end()
            if (ref == null) return
            busy {
                val saved = documents.writeTemplate(ref)
                _events.send(if (saved) ImportCsvEvent.TemplateSaved else ImportCsvEvent.TemplateFailed)
            }
        }

        /** C7: only a preview without errors is saved, all rows in one transaction. */
        fun importAll() {
            val step = _uiState.value.step as? ImportStep.Preview ?: return
            if (_uiState.value.isBusy || !step.preview.isReady) return
            _uiState.update { it.copy(isBusy = true) }
            viewModelScope.launch {
                val event =
                    try {
                        ImportCsvEvent.Imported(commit(step.preview))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: RuntimeException) {
                        ImportCsvEvent.ImportFailed
                    }
                // Saved: the screen is closing and stays busy, or a second tap would save the file again.
                if (event == ImportCsvEvent.ImportFailed) _uiState.update { it.copy(isBusy = false) }
                _events.send(event)
            }
        }

        fun dismissFileError() = _uiState.update { it.copy(fileError = null) }

        private fun busy(block: suspend () -> Unit) {
            _uiState.update { it.copy(isBusy = true) }
            viewModelScope.launch {
                try {
                    block()
                } finally {
                    _uiState.update { it.copy(isBusy = false) }
                }
            }
        }
    }

package com.aha.wealth.presentation.settings.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.common.DefaultDispatcher
import com.aha.wealth.domain.backup.BackupCounts
import com.aha.wealth.domain.backup.BackupDestination
import com.aha.wealth.domain.backup.BackupError
import com.aha.wealth.domain.backup.BackupHeader
import com.aha.wealth.domain.backup.BackupSource
import com.aha.wealth.domain.backup.BackupStorage
import com.aha.wealth.domain.backup.ConfirmResult
import com.aha.wealth.domain.backup.InspectBackupUseCase
import com.aha.wealth.domain.backup.InspectResult
import com.aha.wealth.domain.backup.PrepareResult
import com.aha.wealth.domain.backup.RestoreBackupUseCase
import com.aha.wealth.domain.backup.RestoreCandidate
import com.aha.wealth.domain.backup.SchemaVersionProvider
import com.aha.wealth.domain.lock.ExternalFlowGuard
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject

/** Where S-B3 is. Each step is one screen of the flow: nothing, an error dialog, the password sheet, the dialog. */
sealed interface RestoreStep {
    data object Idle : RestoreStep

    /** "Không thể khôi phục" with the text of [error]. */
    data class Failed(
        val error: BackupError,
    ) : RestoreStep

    /** The sheet titled with the file name; [upgradesTo] is set when the file's schema is older than the app's. */
    data class AskPassword(
        val fileName: String,
        val header: BackupHeader,
        val upgradesTo: Int?,
        val wrongPassword: Boolean = false,
    ) : RestoreStep

    /** "Ghi đè toàn bộ dữ liệu?" with the numbers of the file and of this device (B4). */
    data class AskConfirm(
        val fileName: String,
        val fileCounts: BackupCounts,
        val currentCounts: BackupCounts,
    ) : RestoreStep

    /** The self-backup could not be made, so nothing was replaced (B5). */
    data object SaveFailed : RestoreStep
}

data class RestoreUiState(
    val step: RestoreStep = RestoreStep.Idle,
    val password: String = "",
    /** Checking the file or restoring: the screen shows progress and takes no taps (B14). */
    val isBusy: Boolean = false,
)

sealed interface RestoreEvent {
    data object OpenPicker : RestoreEvent
}

/**
 * S-B3 of F-017. The picker is a system screen of the app's own, so the L6 guard is held from the tap until its
 * result is back. The password lives here only while its sheet is open.
 */
@HiltViewModel
class RestoreViewModel
    @Inject
    constructor(
        private val inspect: InspectBackupUseCase,
        private val restore: RestoreBackupUseCase,
        private val storage: BackupStorage,
        private val externalFlow: ExternalFlowGuard,
        private val schema: SchemaVersionProvider,
        @DefaultDispatcher private val dispatcher: CoroutineDispatcher,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(RestoreUiState())
        val uiState: StateFlow<RestoreUiState> = _uiState.asStateFlow()

        private val _events = Channel<RestoreEvent>(Channel.BUFFERED)
        val events: Flow<RestoreEvent> = _events.receiveAsFlow()

        private var source: BackupSource? = null
        private var candidate: RestoreCandidate? = null

        fun start() {
            if (_uiState.value.isBusy) return
            externalFlow.begin()
            _events.trySend(RestoreEvent.OpenPicker)
        }

        /** The picker's result: null means the user backed out. */
        fun onPicked(destination: BackupDestination?) {
            externalFlow.end()
            if (destination == null || _uiState.value.isBusy) return
            _uiState.update { it.copy(isBusy = true) }
            viewModelScope.launch {
                val opened = withContext(dispatcher) { open(destination) }
                _uiState.update { it.copy(step = opened, password = "", isBusy = false) }
            }
        }

        fun onPasswordChange(value: String) {
            if (_uiState.value.isBusy) return
            _uiState.update { state ->
                val step = state.step
                state.copy(
                    password = value,
                    step = if (step is RestoreStep.AskPassword) step.copy(wrongPassword = false) else step,
                )
            }
        }

        fun onContinue() {
            val ask = _uiState.value.step as? RestoreStep.AskPassword ?: return
            val file = source ?: return
            if (_uiState.value.isBusy) return
            val password = _uiState.value.password
            _uiState.update { it.copy(isBusy = true) }
            viewModelScope.launch {
                when (val result = restore.prepare(file, password)) {
                    is PrepareResult.Ready -> {
                        candidate = result.candidate
                        val step =
                            RestoreStep.AskConfirm(
                                ask.fileName,
                                result.candidate.fileCounts,
                                result.candidate.currentCounts,
                            )
                        _uiState.update { it.copy(step = step, password = "", isBusy = false) }
                    }

                    is PrepareResult.Failed -> {
                        if (result.error == BackupError.WrongPassword) {
                            _uiState.update {
                                it.copy(
                                    step = ask.copy(wrongPassword = true),
                                    password = "",
                                    isBusy = false,
                                )
                            }
                        } else {
                            _uiState.update {
                                it.copy(
                                    step = RestoreStep.Failed(result.error),
                                    password = "",
                                    isBusy = false,
                                )
                            }
                        }
                    }
                }
            }
        }

        fun onOverwrite() {
            val confirm = _uiState.value.step as? RestoreStep.AskConfirm ?: return
            val ready = candidate ?: return
            if (_uiState.value.isBusy) return
            _uiState.update { it.copy(isBusy = true) }
            viewModelScope.launch {
                when (restore.confirm(ready, confirm.fileName)) {
                    ConfirmResult.Staged -> {
                        Unit
                    }

                    // The process restarts; the screen keeps showing progress until then.
                    ConfirmResult.Failed -> {
                        candidate = null
                        _uiState.update { it.copy(step = RestoreStep.SaveFailed, isBusy = false) }
                    }
                }
            }
        }

        fun onDeclineOverwrite() {
            if (_uiState.value.isBusy) return
            candidate?.let(restore::cancel)
            candidate = null
            reset()
        }

        fun onCloseError() = reset()

        fun onPickAnother() {
            reset()
            start()
        }

        /** The password sheet was closed. */
        fun onDismiss() {
            if (_uiState.value.isBusy) return
            reset()
        }

        private fun reset() {
            source = null
            _uiState.value = RestoreUiState()
        }

        private fun open(destination: BackupDestination): RestoreStep {
            val file = storage.source(destination)
            val inspected =
                try {
                    inspect(file)
                } catch (_: IOException) {
                    return RestoreStep.Failed(BackupError.Corrupt)
                }
            return when (inspected) {
                is InspectResult.Failed -> {
                    RestoreStep.Failed(inspected.error)
                }

                is InspectResult.NeedsPassword -> {
                    source = file
                    RestoreStep.AskPassword(
                        fileName = storage.displayName(destination).orEmpty(),
                        header = inspected.header,
                        upgradesTo = if (inspected.upgrades) schema.current() else null,
                    )
                }
            }
        }
    }

package com.aha.wealth.presentation.settings.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.common.Clock
import com.aha.wealth.domain.backup.BackupDestination
import com.aha.wealth.domain.backup.BackupStorage
import com.aha.wealth.domain.backup.ExportBackupUseCase
import com.aha.wealth.domain.backup.ExportResult
import com.aha.wealth.domain.backup.PasswordProblem
import com.aha.wealth.domain.backup.PasswordRules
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
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

data class ExportBackupUiState(
    val fileName: String,
    val password: String = "",
    val confirmation: String = "",
    val showPasswords: Boolean = false,
    /** B2 is checked on the first tap; from then on every edit updates [problem]. */
    val triedOnce: Boolean = false,
    val isWorking: Boolean = false,
    val writeFailed: Boolean = false,
) {
    val problem: PasswordProblem? get() = if (triedOnce) PasswordRules.check(password, confirmation) else null
}

sealed interface ExportBackupEvent {
    data class OpenPicker(
        val fileName: String,
    ) : ExportBackupEvent

    data class Saved(
        val fileName: String,
    ) : ExportBackupEvent
}

/**
 * S-B2 of F-017. The passwords live here only while the sheet is open (B2) and are dropped on dismiss and on save.
 * The picker is a system screen of the app's own, so the L6 guard is held from the tap until its result is back.
 */
@HiltViewModel
class ExportBackupViewModel
    @Inject
    constructor(
        private val exportBackup: ExportBackupUseCase,
        private val storage: BackupStorage,
        private val externalFlow: ExternalFlowGuard,
        clock: Clock,
        zone: ZoneId,
    ) : ViewModel() {
        private val fileName =
            "aha-backup-" +
                DateTimeFormatter.ISO_LOCAL_DATE.format(Instant.ofEpochMilli(clock.nowMillis()).atZone(zone)) +
                ".aha"
        private val _uiState = MutableStateFlow(ExportBackupUiState(fileName))
        val uiState: StateFlow<ExportBackupUiState> = _uiState.asStateFlow()

        private val _events = Channel<ExportBackupEvent>(Channel.BUFFERED)
        val events: Flow<ExportBackupEvent> = _events.receiveAsFlow()

        fun onPasswordChange(value: String) = edit { it.copy(password = value, writeFailed = false) }

        fun onConfirmationChange(value: String) = edit { it.copy(confirmation = value, writeFailed = false) }

        fun onToggleShowPasswords() = edit { it.copy(showPasswords = !it.showPasswords) }

        fun onChooseLocation() {
            if (_uiState.value.isWorking) return
            _uiState.update { it.copy(triedOnce = true, writeFailed = false) }
            if (_uiState.value.problem != null) return
            externalFlow.begin()
            _events.trySend(ExportBackupEvent.OpenPicker(fileName))
        }

        /** The picker's result: null means the user backed out, and the sheet stays as it was. */
        fun onPicked(destination: BackupDestination?) {
            externalFlow.end()
            if (destination == null || _uiState.value.isWorking) return
            val password = _uiState.value.password
            _uiState.update { it.copy(isWorking = true, writeFailed = false) }
            viewModelScope.launch {
                when (exportBackup(destination, password)) {
                    ExportResult.Saved -> {
                        val saved = storage.displayName(destination) ?: fileName
                        _uiState.value = ExportBackupUiState(fileName)
                        _events.trySend(ExportBackupEvent.Saved(saved))
                    }

                    ExportResult.Failed -> {
                        _uiState.update { it.copy(isWorking = false, writeFailed = true) }
                    }
                }
            }
        }

        /** The sheet closed: forget what was typed. */
        fun onDismiss() {
            externalFlow.end()
            _uiState.value = ExportBackupUiState(fileName)
        }

        private fun edit(change: (ExportBackupUiState) -> ExportBackupUiState) {
            if (_uiState.value.isWorking) return
            _uiState.update(change)
        }
    }

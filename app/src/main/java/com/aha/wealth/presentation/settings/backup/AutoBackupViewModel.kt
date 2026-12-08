package com.aha.wealth.presentation.settings.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.common.DefaultDispatcher
import com.aha.wealth.domain.backup.AutoBackupError
import com.aha.wealth.domain.backup.AutoBackupPeriod
import com.aha.wealth.domain.backup.AutoBackupSettings
import com.aha.wealth.domain.backup.BackupFolder
import com.aha.wealth.domain.backup.ConfigureAutoBackupUseCase
import com.aha.wealth.domain.backup.DisableAutoBackupUseCase
import com.aha.wealth.domain.backup.PasswordProblem
import com.aha.wealth.domain.backup.PasswordRules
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
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject

/** The password sheet of S-B4: first for turning on, later for "Đổi mật khẩu". It lives only while the sheet is open. */
data class AutoBackupPasswordState(
    val forChange: Boolean,
    val password: String = "",
    val confirmation: String = "",
    val showPasswords: Boolean = false,
    /** B2 is checked on the first tap; from then on every edit updates [problem]. */
    val triedOnce: Boolean = false,
    val isSaving: Boolean = false,
) {
    val problem: PasswordProblem? get() = if (triedOnce) PasswordRules.check(password, confirmation) else null
}

data class AutoBackupUiState(
    val enabled: Boolean = false,
    val folderName: String? = null,
    val period: AutoBackupPeriod = AutoBackupPeriod.WEEKLY,
    val lastRun: LocalDateTime? = null,
    val error: AutoBackupError? = null,
    val password: AutoBackupPasswordState? = null,
    val askPeriod: Boolean = false,
    val askDisable: Boolean = false,
    /** The system would not keep the permission on the folder that was picked. */
    val folderRefused: Boolean = false,
)

sealed interface AutoBackupEvent {
    data object OpenFolderPicker : AutoBackupEvent

    data object BackupStarted : AutoBackupEvent
}

/**
 * S-B4 of F-017 (F-023). Turning on walks folder → password → weekly → one run now (B12); cancelling at any step
 * leaves it off. The folder picker is a system screen of the app's own, so the L6 guard is held until its result.
 */
@HiltViewModel
class AutoBackupViewModel
    @Inject
    constructor(
        private val settings: AutoBackupSettings,
        private val configure: ConfigureAutoBackupUseCase,
        private val disable: DisableAutoBackupUseCase,
        private val folder: BackupFolder,
        private val externalFlow: ExternalFlowGuard,
        private val zone: ZoneId,
        @DefaultDispatcher private val dispatcher: CoroutineDispatcher,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(AutoBackupUiState())
        val uiState: StateFlow<AutoBackupUiState> = _uiState.asStateFlow()

        private val _events = Channel<AutoBackupEvent>(Channel.BUFFERED)
        val events: Flow<AutoBackupEvent> = _events.receiveAsFlow()

        /** The folder picked while turning on, held until the password is saved or the sheet is cancelled. */
        private var pendingFolder: String? = null
        private var changingFolder = false

        init {
            refresh()
            viewModelScope.launch { settings.lastRunChanges.collect { refresh() } }
        }

        /** The job runs in the background, so the last run and its error change while the screen is away. */
        fun refresh() {
            viewModelScope.launch {
                val tree = settings.treeUri
                val name = tree?.let { withContext(dispatcher) { folder.displayName(it) } }
                _uiState.update {
                    it.copy(
                        enabled = settings.period != AutoBackupPeriod.OFF,
                        folderName = name,
                        period = settings.period.takeIf { period -> period != AutoBackupPeriod.OFF } ?: it.period,
                        lastRun = settings.lastAt.takeIf { at -> at != 0L }?.let(::localTime),
                        error = settings.lastError,
                    )
                }
            }
        }

        fun onToggle(on: Boolean) {
            if (on == _uiState.value.enabled) return
            if (on) openPicker(change = false) else _uiState.update { it.copy(askDisable = true) }
        }

        fun onChooseFolder() = openPicker(change = true)

        private fun openPicker(change: Boolean) {
            changingFolder = change
            _uiState.update { it.copy(folderRefused = false) }
            externalFlow.begin()
            _events.trySend(AutoBackupEvent.OpenFolderPicker)
        }

        /** The picker's result: null means the user backed out, and nothing changes. */
        fun onFolderPicked(treeUri: String?) {
            externalFlow.end()
            if (treeUri == null) return
            if (!folder.keepAccess(treeUri)) {
                _uiState.update { it.copy(folderRefused = true) }
                return
            }
            if (changingFolder) {
                viewModelScope.launch {
                    withContext(dispatcher) { configure.changeFolder(treeUri) }
                    refresh()
                }
            } else {
                pendingFolder = treeUri
                _uiState.update { it.copy(password = AutoBackupPasswordState(forChange = false)) }
            }
        }

        fun onChangePassword() = _uiState.update { it.copy(password = AutoBackupPasswordState(forChange = true)) }

        fun onPasswordChange(value: String) = editPassword { it.copy(password = value) }

        fun onConfirmationChange(value: String) = editPassword { it.copy(confirmation = value) }

        fun onToggleShowPasswords() = editPassword { it.copy(showPasswords = !it.showPasswords) }

        fun onSavePassword() {
            val sheet = _uiState.value.password ?: return
            if (sheet.isSaving) return
            val checked = sheet.copy(triedOnce = true)
            _uiState.update { it.copy(password = checked) }
            if (checked.problem != null) return
            _uiState.update { it.copy(password = checked.copy(isSaving = true)) }
            viewModelScope.launch {
                withContext(dispatcher) {
                    val tree = pendingFolder
                    if (sheet.forChange || tree == null) {
                        configure.changePassword(sheet.password)
                    } else {
                        configure.enable(tree, sheet.password)
                    }
                }
                pendingFolder = null
                _uiState.update { it.copy(password = null) }
                refresh()
            }
        }

        /** The sheet closed without saving: what was typed is forgotten, and a folder picked for nothing is let go. */
        fun onDismissPassword() {
            if (_uiState.value.password?.isSaving == true) return
            pendingFolder?.let(folder::release)
            pendingFolder = null
            _uiState.update { it.copy(password = null) }
        }

        fun onChoosePeriod() = _uiState.update { it.copy(askPeriod = true) }

        fun onPeriod(period: AutoBackupPeriod) {
            _uiState.update { it.copy(askPeriod = false) }
            if (period == settings.period) return
            configure.changePeriod(period)
            refresh()
        }

        fun onDismissPeriod() = _uiState.update { it.copy(askPeriod = false) }

        fun onConfirmDisable() {
            _uiState.update { it.copy(askDisable = false) }
            viewModelScope.launch {
                withContext(dispatcher) { disable() }
                refresh()
            }
        }

        fun onDismissDisable() = _uiState.update { it.copy(askDisable = false) }

        fun onBackUpNow() {
            configure.backUpNow()
            _events.trySend(AutoBackupEvent.BackupStarted)
        }

        private fun editPassword(change: (AutoBackupPasswordState) -> AutoBackupPasswordState) {
            _uiState.update { state ->
                val sheet = state.password
                if (sheet == null || sheet.isSaving) state else state.copy(password = change(sheet))
            }
        }

        private fun localTime(epochMillis: Long): LocalDateTime =
            LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), zone)
    }

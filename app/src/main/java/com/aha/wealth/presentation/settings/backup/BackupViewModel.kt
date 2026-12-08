package com.aha.wealth.presentation.settings.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.domain.backup.AutoBackupSettings
import com.aha.wealth.domain.backup.BackupOverview
import com.aha.wealth.domain.backup.GetBackupOverviewUseCase
import com.aha.wealth.domain.backup.UndoRestoreUseCase
import com.aha.wealth.domain.backup.UndoResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** S-B1 of F-017: the last backup date and the record counts. The overview is null until the first load ends. */
@HiltViewModel
class BackupViewModel
    @Inject
    constructor(
        private val getOverview: GetBackupOverviewUseCase,
        private val undoRestore: UndoRestoreUseCase,
        private val autoSettings: AutoBackupSettings,
    ) : ViewModel() {
        private val _overview = MutableStateFlow<BackupOverview?>(null)
        val overview: StateFlow<BackupOverview?> = _overview.asStateFlow()

        private val _undoFailed = MutableStateFlow(false)

        /** True until the screen has told the user that going back did not work (B8). */
        val undoFailed: StateFlow<Boolean> = _undoFailed.asStateFlow()

        init {
            refresh()
            // An automatic run in the background changes the error line and the last backup date.
            viewModelScope.launch { autoSettings.lastRunChanges.collect { refresh() } }
        }

        /** B8: go back to the data from before the last restore. In the app the process restarts when it works. */
        fun undo() {
            viewModelScope.launch {
                when (undoRestore()) {
                    UndoResult.Undone -> Unit
                    UndoResult.NothingToUndo -> refresh()
                    UndoResult.Failed -> _undoFailed.value = true
                }
            }
        }

        fun onUndoFailedShown() {
            _undoFailed.value = false
        }

        /** Counts and the last backup date change while another screen or a sheet is in front. */
        fun refresh() {
            viewModelScope.launch { _overview.value = getOverview() }
        }
    }

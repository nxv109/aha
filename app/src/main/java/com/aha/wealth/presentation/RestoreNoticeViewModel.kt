package com.aha.wealth.presentation

import androidx.lifecycle.ViewModel
import com.aha.wealth.domain.backup.BackupSettings
import com.aha.wealth.domain.backup.RestoreNotice
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

/**
 * S0 of F-017: the app restarts after a restore or an undo, so the result is left in the settings
 * and told once, on the first screen after the restart.
 */
@HiltViewModel
class RestoreNoticeViewModel @Inject constructor(
    private val settings: BackupSettings,
) : ViewModel() {
    private val _notice = MutableStateFlow(settings.restoreNotice)
    val notice: StateFlow<RestoreNotice?> = _notice.asStateFlow()

    /** The notice has been shown: it must not come back on the next start. */
    fun onShown() {
        settings.restoreNotice = null
        _notice.value = null
    }
}

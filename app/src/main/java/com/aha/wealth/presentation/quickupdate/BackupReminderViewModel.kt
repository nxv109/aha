package com.aha.wealth.presentation.quickupdate

import androidx.lifecycle.ViewModel
import com.aha.wealth.domain.backup.BackupSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/** B10 of F-017: the day of the last backup for the quick-update result; null when there was none. */
@HiltViewModel
class BackupReminderViewModel @Inject constructor(
    private val settings: BackupSettings,
    private val zone: ZoneId,
) : ViewModel() {
    private val _lastBackupDate = MutableStateFlow(read())
    val lastBackupDate: StateFlow<LocalDate?> = _lastBackupDate.asStateFlow()

    /** The export sheet closed: a backup may have been written. */
    fun refresh() {
        _lastBackupDate.value = read()
    }

    private fun read(): LocalDate? =
        settings.lastBackupAt.takeIf { it != 0L }?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
}

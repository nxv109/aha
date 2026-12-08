package com.aha.wealth.presentation.settings.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.domain.backup.BackupOverview
import com.aha.wealth.domain.backup.GetBackupOverviewUseCase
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
    ) : ViewModel() {
        private val _overview = MutableStateFlow<BackupOverview?>(null)
        val overview: StateFlow<BackupOverview?> = _overview.asStateFlow()

        init {
            refresh()
        }

        /** Counts and the last backup date change while another screen or a sheet is in front. */
        fun refresh() {
            viewModelScope.launch { _overview.value = getOverview() }
        }
    }

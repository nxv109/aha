package com.aha.wealth.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.domain.settings.AppSettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settings: AppSettingsRepository,
) : ViewModel() {
    /** F-009: the "Ẩn số tiền" switch saves the same setting as the eye on S0 (H1). */
    fun setHideAmounts(hide: Boolean) {
        viewModelScope.launch { settings.setHideAmounts(hide) }
    }
}

package com.aha.wealth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.designsystem.AmountVisibility
import com.aha.wealth.domain.settings.AppSettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** F-009 H1: the one hide state every screen follows. H2: hidden until the setting has been read. */
@HiltViewModel
class AmountVisibilityViewModel @Inject constructor(
    settings: AppSettingsRepository,
) : ViewModel() {
    val visibility: StateFlow<AmountVisibility> =
        settings
            .observeHideAmounts()
            .map { hide -> if (hide) AmountVisibility.HIDDEN else AmountVisibility.VISIBLE }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AmountVisibility.HIDDEN)
}

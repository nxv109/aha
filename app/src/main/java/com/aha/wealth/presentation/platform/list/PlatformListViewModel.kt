package com.aha.wealth.presentation.platform.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.domain.platform.ObservePlatformsUseCase
import com.aha.wealth.domain.platform.PlatformListItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

data class PlatformListUiState(
    val isLoading: Boolean = true,
    val active: List<PlatformListItem> = emptyList(),
    val archived: List<PlatformListItem> = emptyList(),
    val archivedExpanded: Boolean = false,
) {
    val isEmpty: Boolean get() = !isLoading && active.isEmpty() && archived.isEmpty()
}

@HiltViewModel
class PlatformListViewModel @Inject constructor(
    observePlatforms: ObservePlatformsUseCase,
) : ViewModel() {
    private val archivedExpanded = MutableStateFlow(false)

    val uiState: StateFlow<PlatformListUiState> =
        combine(observePlatforms(), archivedExpanded) { groups, expanded ->
            PlatformListUiState(
                isLoading = false,
                active = groups.active,
                archived = groups.archived,
                archivedExpanded = expanded,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlatformListUiState())

    fun toggleArchived() {
        archivedExpanded.update { !it }
    }
}

package com.aha.wealth.presentation.platform.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.navigation.PlatformRoutes
import com.aha.wealth.domain.platform.Platform
import com.aha.wealth.domain.platform.PlatformRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlatformDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    repository: PlatformRepository,
) : ViewModel() {
    private val platformState = MutableStateFlow<Platform?>(null)
    val platform: StateFlow<Platform?> = platformState.asStateFlow()

    init {
        val id = checkNotNull(savedStateHandle.get<String>(PlatformRoutes.ARG_ID))
        viewModelScope.launch { platformState.value = repository.getById(id) }
    }
}

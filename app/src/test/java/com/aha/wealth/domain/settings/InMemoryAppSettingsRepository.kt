package com.aha.wealth.domain.settings

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class InMemoryAppSettingsRepository(
    hideAmounts: Boolean = false,
) : AppSettingsRepository {
    val hideAmounts = MutableStateFlow(hideAmounts)

    override fun observeHideAmounts(): Flow<Boolean> = hideAmounts

    override suspend fun setHideAmounts(hide: Boolean) {
        hideAmounts.value = hide
    }
}

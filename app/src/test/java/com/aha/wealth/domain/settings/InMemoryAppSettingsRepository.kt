package com.aha.wealth.domain.settings

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class InMemoryAppSettingsRepository(
    hideAmounts: Boolean = false,
    reminderDays: Int = UpdateReminderDays.DEFAULT,
) : AppSettingsRepository {
    val hideAmounts = MutableStateFlow(hideAmounts)
    val reminderDays = MutableStateFlow(reminderDays)

    override fun observeHideAmounts(): Flow<Boolean> = hideAmounts

    override suspend fun setHideAmounts(hide: Boolean) {
        hideAmounts.value = hide
    }

    override fun observeReminderDays(): Flow<Int> = reminderDays

    override suspend fun setReminderDays(days: Int) {
        require(UpdateReminderDays.isValid(days))
        reminderDays.value = days
    }
}

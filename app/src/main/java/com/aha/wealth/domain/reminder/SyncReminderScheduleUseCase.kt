package com.aha.wealth.domain.reminder

import com.aha.wealth.domain.settings.AppSettingsRepository
import com.aha.wealth.domain.settings.UpdateReminderDays
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** R4 of F-019: on when `update_reminder_days` names a number of days, off when it is 0. */
class SyncReminderScheduleUseCase
    @Inject
    constructor(
        private val appSettings: AppSettingsRepository,
        private val scheduler: ReminderScheduler,
    ) {
        suspend operator fun invoke() {
            scheduler.sync(appSettings.observeReminderDays().first() != UpdateReminderDays.OFF)
        }
    }

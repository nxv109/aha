package com.aha.wealth.domain.reminder

import com.aha.wealth.core.common.Clock
import com.aha.wealth.domain.lock.DeviceSettings
import com.aha.wealth.domain.settings.AppSettingsRepository
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject

sealed interface ReminderCheck {
    data class Notified(
        val days: Long,
    ) : ReminderCheck

    data object Skipped : ReminderCheck
}

/** One check of F-019 R3, run by the periodic job (R4): it reads what is stored, notifies, and remembers when. */
class CheckUpdateReminderUseCase
    @Inject
    constructor(
        private val appSettings: AppSettingsRepository,
        private val source: ReminderSource,
        private val lock: DeviceSettings,
        private val reminder: ReminderSettings,
        private val access: NotificationAccess,
        private val notifier: ReminderNotifier,
        private val clock: Clock,
        private val zone: ZoneId,
    ) {
        suspend operator fun invoke(): ReminderCheck {
            // R2: the last quick update, or the PIN setup before the first one; with neither, nothing to count from.
            val anchor =
                source.latestQuickUpdateAt() ?: lock.lockSetupAt.takeIf { it != 0L } ?: return ReminderCheck.Skipped
            val now = clock.nowMillis()
            val input =
                ReminderInput(
                    thresholdDays = appSettings.observeReminderDays().first(),
                    anchor = zoned(anchor),
                    hasTrackedAssets = source.hasTrackedAssets(),
                    notificationsAllowed = access.enabled(),
                    lastReminder = reminder.lastReminderAt.takeIf { it != 0L }?.let(::zoned),
                )
            val days = ReminderPolicy.daysToNotify(input, zoned(now)) ?: return ReminderCheck.Skipped
            notifier.show(days)
            reminder.lastReminderAt = now
            return ReminderCheck.Notified(days)
        }

        private fun zoned(millis: Long): ZonedDateTime = Instant.ofEpochMilli(millis).atZone(zone)
    }

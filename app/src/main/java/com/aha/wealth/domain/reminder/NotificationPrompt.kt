package com.aha.wealth.domain.reminder

import com.aha.wealth.domain.lock.ExternalFlowGuard
import com.aha.wealth.domain.settings.AppSettingsRepository
import com.aha.wealth.domain.settings.UpdateReminderDays
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * R7 of F-019: the app's explanation before Android's notification permission dialog. It is offered once, after the
 * first PIN or after days are chosen in Settings, and only while the reminder is on and Android still has something
 * to ask. Whatever the owner answers, it is not offered again by itself.
 */
class NotificationPrompt @Inject constructor(
    private val appSettings: AppSettingsRepository,
    private val access: NotificationAccess,
    private val settings: ReminderSettings,
    private val externalFlow: ExternalFlowGuard,
) {
    /** The reminder days to explain, or null when there is nothing to offer. */
    suspend fun daysToAsk(): Int? {
        val days = appSettings.observeReminderDays().first()
        val offer = days != UpdateReminderDays.OFF && !settings.notificationPromptShown && access.canAsk()
        return days.takeIf { offer }
    }

    /** "Để sau". */
    fun onLater() {
        settings.notificationPromptShown = true
    }

    /** "Cho phép": Android's dialog opens; L6 keeps that time from counting as time away. */
    fun onAsk() {
        settings.notificationPromptShown = true
        externalFlow.begin()
    }

    /** Android's dialog closed, with any answer. */
    fun onAnswered() {
        externalFlow.end()
    }
}

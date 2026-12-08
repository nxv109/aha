package com.aha.wealth.domain.reminder

import com.aha.wealth.domain.lock.ExternalFlowGuard
import com.aha.wealth.domain.settings.InMemoryAppSettingsRepository
import com.aha.wealth.domain.settings.UpdateReminderDays
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** R7 of F-019: the explanation before Android's permission dialog is offered once, only where it can help. */
class NotificationPromptTest {
    private val appSettings = InMemoryAppSettingsRepository()
    private val access = FakeNotificationAccess(enabled = false, canAsk = true)
    private val reminder = InMemoryReminderSettings()
    private val guard = ExternalFlowGuard()
    private val prompt = NotificationPrompt(appSettings, access, reminder, guard)

    @Test
    fun aDeviceThatCanStillAskGetsTheReminderDays() =
        runTest {
            appSettings.reminderDays.value = 45

            assertEquals(45, prompt.daysToAsk())
        }

    @Test
    fun noPromptWhenTheReminderIsOff() =
        runTest {
            appSettings.reminderDays.value = UpdateReminderDays.OFF

            assertNull(prompt.daysToAsk())
        }

    @Test
    fun noPromptWhenAndroidHasNoPermissionToAskFor() =
        runTest {
            access.canAsk = false

            assertNull(prompt.daysToAsk())
        }

    @Test
    fun laterIsRememberedAndNeverAskedAgain() =
        runTest {
            prompt.onLater()

            assertTrue(reminder.notificationPromptShown)
            assertNull(prompt.daysToAsk())
            assertFalse(guard.inProgress)
        }

    @Test
    fun askingHoldsTheLockGuardUntilTheAnswerComesBack() =
        runTest {
            prompt.onAsk()

            assertTrue(reminder.notificationPromptShown)
            assertTrue(guard.inProgress)
            assertNull(prompt.daysToAsk())

            prompt.onAnswered()

            assertFalse(guard.inProgress)
        }
}

package com.aha.wealth.core.security

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** F-019: `last_reminder_at` lives in the device file, so a backup never carries it. */
@RunWith(RobolectricTestRunner::class)
class DeviceSettingsStoreReminderTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun theLastReminderStartsAtZeroAndSurvivesANewInstanceUnderTheSpecKey() {
        assertEquals(0L, DeviceSettingsStore(context).lastReminderAt)

        DeviceSettingsStore(context).lastReminderAt = 1_765_000_000_000L

        assertEquals(1_765_000_000_000L, DeviceSettingsStore(context).lastReminderAt)
        val prefs = context.getSharedPreferences("aha_device", Context.MODE_PRIVATE)
        assertEquals(1_765_000_000_000L, prefs.getLong("last_reminder_at", -1))
    }

    @Test
    fun thePermissionPromptIsNotShownUntilMarkedAndThenStaysMarked() {
        assertEquals(false, DeviceSettingsStore(context).notificationPromptShown)

        DeviceSettingsStore(context).notificationPromptShown = true

        assertEquals(true, DeviceSettingsStore(context).notificationPromptShown)
        val prefs = context.getSharedPreferences("aha_device", Context.MODE_PRIVATE)
        assertEquals(true, prefs.getBoolean("notification_prompt_shown", false))
    }
}

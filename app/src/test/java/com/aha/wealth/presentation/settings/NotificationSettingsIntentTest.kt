package com.aha.wealth.presentation.settings

import android.provider.Settings
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** F-021: "Mở cài đặt thông báo" opens Android's notification settings of Aha itself. */
@RunWith(RobolectricTestRunner::class)
class NotificationSettingsIntentTest {
    @Test
    fun itNamesTheAppNotificationSettingsOfThisPackage() {
        val intent = notificationSettingsIntent("com.aha.wealth")

        assertEquals(Settings.ACTION_APP_NOTIFICATION_SETTINGS, intent.action)
        assertEquals("com.aha.wealth", intent.getStringExtra(Settings.EXTRA_APP_PACKAGE))
    }
}

package com.aha.wealth.data.reminder

import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.aha.wealth.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/** R8 of F-019: the reminder, its channel, and where a tap leads (R6). */
@RunWith(RobolectricTestRunner::class)
class AndroidReminderNotifierTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val notifier = AndroidReminderNotifier(context)

    private fun shown(): List<Notification> = shadowOf(manager).allNotifications

    @Test
    fun itShowsTheRealDayCountAndNoAmount() {
        notifier.show(37)

        val notification = shown().single()
        assertEquals("Đã 37 ngày bạn chưa cập nhật", notification.extras.getString(Notification.EXTRA_TITLE))
        assertEquals(
            "Chạm để cập nhật nhanh giá trị tài sản.",
            notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString(),
        )
        assertEquals("update_reminder", notification.channelId)
        assertTrue(notification.flags and Notification.FLAG_AUTO_CANCEL != 0)
    }

    @Test
    fun aTapOpensTheAppWithTheQuickUpdateDestination() {
        notifier.show(30)

        val intent = shadowOf(shown().single().contentIntent).savedIntent
        assertEquals(ComponentName(context, MainActivity::class.java), intent.component)
        assertEquals("quick-update", intent.getStringExtra("aha.destination"))
    }

    @Test
    fun theChannelIsNamedForTheReminder() {
        notifier.show(30)

        val channel = manager.getNotificationChannel("update_reminder")
        assertEquals("Nhắc cập nhật", channel.name)
        assertEquals("Nhắc khi đã lâu chưa cập nhật giá trị tài sản", channel.description)
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, channel.importance)
    }

    @Test
    fun aSecondReminderReplacesTheFirst() {
        notifier.show(30)
        notifier.show(37)

        assertEquals("Đã 37 ngày bạn chưa cập nhật", shown().single().extras.getString(Notification.EXTRA_TITLE))
    }

    @Test
    fun cancelTakesTheReminderAway() {
        notifier.show(30)

        notifier.cancel()

        assertTrue(shown().isEmpty())
    }

    @Test
    fun notificationsTurnedOffShowNothing() {
        shadowOf(manager).setNotificationsEnabled(false)

        notifier.show(30)

        assertTrue(shown().isEmpty())
        assertFalse(AndroidNotificationAccess(context).enabled())
    }

    @Test
    fun accessFollowsWhatAndroidAllows() {
        assertTrue(AndroidNotificationAccess(context).enabled())
    }
}

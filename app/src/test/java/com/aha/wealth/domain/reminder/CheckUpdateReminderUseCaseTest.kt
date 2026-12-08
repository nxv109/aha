package com.aha.wealth.domain.reminder

import com.aha.wealth.core.common.Clock
import com.aha.wealth.domain.lock.InMemoryDeviceSettings
import com.aha.wealth.domain.settings.InMemoryAppSettingsRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

/** R2 and R3 of F-019 over the stored values: which anchor counts, what is shown, and what is remembered. */
class CheckUpdateReminderUseCaseTest {
    private val zone = ZoneId.of("Asia/Ho_Chi_Minh")
    private var now = millis(2026, 12, 31, 10, 0)
    private val clock =
        object : Clock {
            override fun nowMillis(): Long = now
        }

    private val appSettings = InMemoryAppSettingsRepository()
    private val source = FakeReminderSource()
    private val lock = InMemoryDeviceSettings()
    private val reminder = InMemoryReminderSettings()
    private val access = FakeNotificationAccess()
    private val notifier = FakeReminderNotifier()
    private val check =
        CheckUpdateReminderUseCase(appSettings, source, lock, reminder, access, notifier, clock, zone)

    private fun millis(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
    ): Long =
        LocalDateTime
            .of(year, month, day, hour, minute)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

    @Test
    fun thirtyDaysAfterTheLastQuickUpdateItNotifiesAndRemembersWhen() =
        runTest {
            source.latestQuickUpdateAt = millis(2026, 12, 1, 20, 0)

            assertEquals(ReminderCheck.Notified(30), check())

            assertEquals(listOf("show:30"), notifier.calls)
            assertEquals(now, reminder.lastReminderAt)
        }

    @Test
    fun aSecondRunTheSameDayShowsNothingMoreAndSevenDaysLaterItSpeaksAgain() =
        runTest {
            source.latestQuickUpdateAt = millis(2026, 12, 1, 20, 0)
            check()
            now = millis(2026, 12, 31, 16, 0)

            assertEquals(ReminderCheck.Skipped, check())

            now = millis(2027, 1, 7, 10, 0)
            assertEquals(ReminderCheck.Notified(37), check())
            assertEquals(listOf("show:30", "show:37"), notifier.calls)
        }

    @Test
    fun withoutAQuickUpdateItCountsFromWhenThePinWasSet() =
        runTest {
            lock.lockSetupAt = millis(2026, 12, 1, 8, 0)

            assertEquals(ReminderCheck.Notified(30), check())
        }

    @Test
    fun withNeitherAQuickUpdateNorAPinItStaysQuiet() =
        runTest {
            assertEquals(ReminderCheck.Skipped, check())
            assertTrue(notifier.calls.isEmpty())
        }

    @Test
    fun itUsesTheChosenNumberOfDays() =
        runTest {
            source.latestQuickUpdateAt = millis(2026, 12, 1, 20, 0)
            appSettings.setReminderDays(45)

            assertEquals(ReminderCheck.Skipped, check())
            assertEquals(0L, reminder.lastReminderAt)
        }

    @Test
    fun turnedOffNoTrackedAssetOrNoPermissionKeepsItQuiet() =
        runTest {
            source.latestQuickUpdateAt = millis(2026, 12, 1, 20, 0)

            appSettings.setReminderDays(0)
            assertEquals(ReminderCheck.Skipped, check())

            appSettings.setReminderDays(30)
            source.hasTrackedAssets = false
            assertEquals(ReminderCheck.Skipped, check())

            source.hasTrackedAssets = true
            access.enabled = false
            assertEquals(ReminderCheck.Skipped, check())

            assertTrue(notifier.calls.isEmpty())
        }
}

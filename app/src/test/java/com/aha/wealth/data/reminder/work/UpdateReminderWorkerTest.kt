package com.aha.wealth.data.reminder.work

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.ListenableWorker.Result
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import com.aha.wealth.core.common.Clock
import com.aha.wealth.domain.lock.InMemoryDeviceSettings
import com.aha.wealth.domain.reminder.CheckUpdateReminderUseCase
import com.aha.wealth.domain.reminder.FakeNotificationAccess
import com.aha.wealth.domain.reminder.FakeReminderNotifier
import com.aha.wealth.domain.reminder.FakeReminderSource
import com.aha.wealth.domain.reminder.InMemoryReminderSettings
import com.aha.wealth.domain.settings.InMemoryAppSettingsRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDateTime
import java.time.ZoneId

/** R3 and R4 of F-019: each periodic run checks once, and a run never fails or retries. */
@RunWith(RobolectricTestRunner::class)
class UpdateReminderWorkerTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val zone = ZoneId.of("Asia/Ho_Chi_Minh")
    private val now =
        LocalDateTime
            .of(2026, 12, 31, 10, 0)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
    private val source =
        FakeReminderSource(
            latestQuickUpdateAt =
                LocalDateTime
                    .of(2026, 12, 1, 9, 0)
                    .atZone(zone)
                    .toInstant()
                    .toEpochMilli(),
        )
    private val reminder = InMemoryReminderSettings()
    private val notifier = FakeReminderNotifier()

    private fun worker(): UpdateReminderWorker =
        TestListenableWorkerBuilder<UpdateReminderWorker>(context)
            .setWorkerFactory(
                object : WorkerFactory() {
                    override fun createWorker(
                        appContext: Context,
                        workerClassName: String,
                        workerParameters: WorkerParameters,
                    ): ListenableWorker =
                        UpdateReminderWorker(
                            appContext,
                            workerParameters,
                            CheckUpdateReminderUseCase(
                                InMemoryAppSettingsRepository(),
                                source,
                                InMemoryDeviceSettings(),
                                reminder,
                                FakeNotificationAccess(),
                                notifier,
                                object : Clock {
                                    override fun nowMillis(): Long = now
                                },
                                zone,
                            ),
                        )
                },
            ).build()

    @Test
    fun aDueRunShowsOneReminderAndASecondRunTheSameDayShowsNoMore() =
        runBlocking {
            assertEquals(Result.success(), worker().doWork())
            assertEquals(listOf("show:30"), notifier.calls)
            assertEquals(now, reminder.lastReminderAt)

            assertEquals(Result.success(), worker().doWork())
            assertEquals(listOf("show:30"), notifier.calls)
        }
}

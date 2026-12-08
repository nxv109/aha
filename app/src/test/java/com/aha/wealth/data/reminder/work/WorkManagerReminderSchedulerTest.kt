package com.aha.wealth.data.reminder.work

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.concurrent.TimeUnit

/** R4 of F-019: one periodic check every 6 hours, with no condition, kept as it is when synced again. */
@RunWith(RobolectricTestRunner::class)
class WorkManagerReminderSchedulerTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val scheduler = WorkManagerReminderScheduler(context)
    private lateinit var workManager: WorkManager

    @Before
    fun startWorkManager() {
        WorkManagerTestInitHelper.initializeTestWorkManager(context, Configuration.Builder().build())
        workManager = WorkManager.getInstance(context)
    }

    private fun infos() = workManager.getWorkInfosForUniqueWork("update_reminder").get()

    @Test
    fun onQueuesOneCheckEverySixHoursThatStartsAtOnceWithNoCondition() {
        scheduler.sync(true)

        val info = infos().single()
        assertEquals(WorkInfo.State.ENQUEUED, info.state)
        assertEquals(TimeUnit.HOURS.toMillis(6), info.periodicityInfo?.repeatIntervalMillis)
        assertEquals(0L, info.initialDelayMillis)
        assertEquals(NetworkType.NOT_REQUIRED, info.constraints.requiredNetworkType)
        assertFalse(info.constraints.requiresBatteryNotLow())
        assertFalse(info.constraints.requiresCharging())
    }

    @Test
    fun onAgainKeepsTheCheckAlreadyQueued() {
        scheduler.sync(true)
        val first = infos().single().id

        scheduler.sync(true)

        assertEquals(first, infos().single().id)
    }

    @Test
    fun offCancelsTheCheck() {
        scheduler.sync(true)

        scheduler.sync(false)

        val infos = infos()
        assertFalse(infos.isEmpty())
        assertTrue(infos.all { it.state == WorkInfo.State.CANCELLED })
    }
}

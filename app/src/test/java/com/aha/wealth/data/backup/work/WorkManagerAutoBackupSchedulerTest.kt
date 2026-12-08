package com.aha.wealth.data.backup.work

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.aha.wealth.domain.backup.AutoBackupPeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.concurrent.TimeUnit

/** B11 and B12 of F-017: the periodic job, its conditions, the run right after turning on, and turning it off. */
@RunWith(RobolectricTestRunner::class)
class WorkManagerAutoBackupSchedulerTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val scheduler = WorkManagerAutoBackupScheduler(context)
    private lateinit var workManager: WorkManager

    @Before
    fun startWorkManager() {
        WorkManagerTestInitHelper.initializeTestWorkManager(context, Configuration.Builder().build())
        workManager = WorkManager.getInstance(context)
    }

    private fun infos(name: String) = workManager.getWorkInfosForUniqueWork(name).get()

    @Test
    fun weeklyIsEverySevenDaysAndMonthlyEveryThirty() {
        scheduler.schedule(AutoBackupPeriod.WEEKLY)
        assertEquals(
            TimeUnit.DAYS.toMillis(7),
            infos(WorkManagerAutoBackupScheduler.PERIODIC).single().periodicityInfo?.repeatIntervalMillis,
        )

        scheduler.schedule(AutoBackupPeriod.MONTHLY)
        assertEquals(
            TimeUnit.DAYS.toMillis(30),
            infos(WorkManagerAutoBackupScheduler.PERIODIC).single().periodicityInfo?.repeatIntervalMillis,
        )
    }

    @Test
    fun theJobNeedsABatteryThatIsNotLowAndStorageThatIsNotFull() {
        scheduler.schedule(AutoBackupPeriod.WEEKLY)

        val constraints = infos(WorkManagerAutoBackupScheduler.PERIODIC).single().constraints
        assertTrue(constraints.requiresBatteryNotLow())
        assertTrue(constraints.requiresStorageNotLow())
    }

    @Test
    fun schedulingAloneQueuesNoRunNow() {
        scheduler.schedule(AutoBackupPeriod.WEEKLY)

        assertTrue(infos(WorkManagerAutoBackupScheduler.NOW).isEmpty())
    }

    @Test
    fun runNowQueuesOneRunWithTheSameConditions() {
        scheduler.runNow()

        val now = infos(WorkManagerAutoBackupScheduler.NOW).single()
        assertTrue(now.state == WorkInfo.State.ENQUEUED || now.state == WorkInfo.State.RUNNING)
        assertTrue(now.constraints.requiresBatteryNotLow())
        assertEquals(null, now.periodicityInfo)
    }

    @Test
    fun theFirstPeriodicRunWaitsAFullPeriodSoTheRunNowIsNotDoubled() {
        scheduler.schedule(AutoBackupPeriod.WEEKLY)

        assertEquals(
            TimeUnit.DAYS.toMillis(7),
            infos(WorkManagerAutoBackupScheduler.PERIODIC).single().initialDelayMillis,
        )
    }

    @Test
    fun scheduledAgainThereIsStillOneJob() {
        scheduler.schedule(AutoBackupPeriod.WEEKLY)
        scheduler.schedule(AutoBackupPeriod.MONTHLY)

        assertEquals(1, infos(WorkManagerAutoBackupScheduler.PERIODIC).size)
    }

    @Test
    fun askingTwiceForARunNowStillQueuesOne() {
        scheduler.runNow()
        scheduler.runNow()

        assertEquals(1, infos(WorkManagerAutoBackupScheduler.NOW).count { it.state == WorkInfo.State.ENQUEUED })
    }

    @Test
    fun cancelRemovesBothJobs() {
        scheduler.schedule(AutoBackupPeriod.WEEKLY)
        scheduler.runNow()

        scheduler.cancel()

        assertTrue(infos(WorkManagerAutoBackupScheduler.PERIODIC).all { it.state == WorkInfo.State.CANCELLED })
        assertTrue(infos(WorkManagerAutoBackupScheduler.NOW).all { it.state == WorkInfo.State.CANCELLED })
    }

    @Test
    fun schedulingOffCancelsInsteadOfQueuing() {
        scheduler.schedule(AutoBackupPeriod.WEEKLY)

        scheduler.schedule(AutoBackupPeriod.OFF)

        assertTrue(infos(WorkManagerAutoBackupScheduler.PERIODIC).all { it.state == WorkInfo.State.CANCELLED })
    }
}

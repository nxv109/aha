package com.aha.wealth.data.reminder.work

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.aha.wealth.domain.reminder.ReminderScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * [ReminderScheduler] over WorkManager (R4): a check every 6 hours, so each day has one inside 09:00–21:00. No
 * network or battery condition and no initial delay: the first check runs as soon as it is queued. KEEP leaves a
 * queued check alone, so syncing at every start does not push it back.
 */
class WorkManagerReminderScheduler
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : ReminderScheduler {
        override fun sync(enabled: Boolean) {
            val workManager = WorkManager.getInstance(context)
            if (!enabled) {
                workManager.cancelUniqueWork(NAME)
                return
            }
            workManager.enqueueUniquePeriodicWork(
                NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<UpdateReminderWorker>(INTERVAL_HOURS, TimeUnit.HOURS).build(),
            )
        }

        companion object {
            const val NAME = "update_reminder"
            private const val INTERVAL_HOURS = 6L
        }
    }

package com.aha.wealth.data.backup.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.aha.wealth.domain.backup.AutoBackupPeriod
import com.aha.wealth.domain.backup.AutoBackupScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * [AutoBackupScheduler] over WorkManager (B11, B12): every 7 or 30 days while the battery is not low and the storage
 * is not full, plus a single run on request. The periodic job waits one full period for its first run so the run
 * that starts now is not doubled.
 */
class WorkManagerAutoBackupScheduler
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : AutoBackupScheduler {
        private val workManager get() = WorkManager.getInstance(context)
        private val constraints =
            Constraints
                .Builder()
                .setRequiresBatteryNotLow(
                    true,
                ).setRequiresStorageNotLow(true)
                .build()

        override fun schedule(period: AutoBackupPeriod) {
            val days =
                when (period) {
                    AutoBackupPeriod.WEEKLY -> 7L
                    AutoBackupPeriod.MONTHLY -> 30L
                    AutoBackupPeriod.OFF -> return cancel()
                }
            workManager.enqueueUniquePeriodicWork(
                PERIODIC,
                ExistingPeriodicWorkPolicy.UPDATE,
                PeriodicWorkRequestBuilder<AutoBackupWorker>(days, TimeUnit.DAYS)
                    .setInitialDelay(days, TimeUnit.DAYS)
                    .setConstraints(constraints)
                    .build(),
            )
        }

        override fun runNow() {
            workManager.enqueueUniqueWork(
                NOW,
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<AutoBackupWorker>().setConstraints(constraints).build(),
            )
        }

        override fun cancel() {
            workManager.cancelUniqueWork(PERIODIC)
            workManager.cancelUniqueWork(NOW)
        }

        companion object {
            const val PERIODIC = "aha_auto_backup_periodic"
            const val NOW = "aha_auto_backup_now"
        }
    }

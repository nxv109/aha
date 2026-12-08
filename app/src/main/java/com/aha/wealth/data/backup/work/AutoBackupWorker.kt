package com.aha.wealth.data.backup.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.aha.wealth.domain.backup.AutoBackupError
import com.aha.wealth.domain.backup.AutoBackupOutcome
import com.aha.wealth.domain.backup.AutoBackupPeriod
import com.aha.wealth.domain.backup.AutoBackupSettings
import com.aha.wealth.domain.backup.RunAutoBackupUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * B11 of F-017: one automatic backup. It needs nothing from the lock, so it runs while the app is locked. A failed
 * write is tried again with WorkManager's backoff up to [MAX_ATTEMPTS] times in all; any other error waits for the
 * next period, because trying again cannot fix a lost folder permission or a lost key.
 */
@HiltWorker
class AutoBackupWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val runAutoBackup: RunAutoBackupUseCase,
        private val settings: AutoBackupSettings,
    ) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            // The job can outlive the setting for a moment, for example when it was queued as the user turned it off.
            if (settings.period == AutoBackupPeriod.OFF) return Result.success()
            return when (val outcome = runAutoBackup()) {
                AutoBackupOutcome.Saved -> {
                    Result.success()
                }

                is AutoBackupOutcome.Failed -> {
                    if (outcome.error == AutoBackupError.WRITE_FAILED && runAttemptCount + 1 < MAX_ATTEMPTS) {
                        Result.retry()
                    } else {
                        Result.failure()
                    }
                }
            }
        }

        companion object {
            const val MAX_ATTEMPTS = 3
        }
    }

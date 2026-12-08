package com.aha.wealth.data.reminder.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.aha.wealth.domain.reminder.CheckUpdateReminderUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * R4 of F-019: one check of the update reminder. It needs nothing from the lock. It always succeeds: a check that
 * stays quiet is not a failure, and the next one comes 6 hours later anyway.
 */
@HiltWorker
class UpdateReminderWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val check: CheckUpdateReminderUseCase,
    ) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            check()
            return Result.success()
        }
    }

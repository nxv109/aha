package com.aha.wealth.domain.backup

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.DefaultDispatcher
import com.aha.wealth.data.backup.BackupCounter
import com.aha.wealth.data.backup.BackupPaths
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/** What S-B1 shows: when the last export was and what is in the database now. */
data class BackupOverview(
    val lastBackupDate: LocalDate?,
    val daysAgo: Int?,
    val counts: BackupCounts,
)

class GetBackupOverviewUseCase
    @Inject
    constructor(
        private val counter: BackupCounter,
        private val paths: BackupPaths,
        private val settings: BackupSettings,
        private val clock: Clock,
        private val zone: ZoneId,
        @DefaultDispatcher private val dispatcher: CoroutineDispatcher,
    ) {
        suspend operator fun invoke(): BackupOverview {
            val counts = withContext(dispatcher) { counter.count(paths.databaseFile) }
            val last = settings.lastBackupAt
            if (last == 0L) return BackupOverview(null, null, counts)
            val date = Instant.ofEpochMilli(last).atZone(zone).toLocalDate()
            val today = Instant.ofEpochMilli(clock.nowMillis()).atZone(zone).toLocalDate()
            return BackupOverview(date, ChronoUnit.DAYS.between(date, today).toInt(), counts)
        }
    }

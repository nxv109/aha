package com.aha.wealth.domain.backup

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.DefaultDispatcher
import com.aha.wealth.data.backup.BackupCounter
import com.aha.wealth.data.backup.BackupPaths
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/** What S-B1 shows: when the last export was and what is in the database now. */
data class BackupOverview(
    val lastBackupDate: LocalDate?,
    val daysAgo: Int?,
    val counts: BackupCounts,
    /** When the data before the last restore was saved; null when there is no self-backup to go back to (B8). */
    val preRestoreSavedAt: LocalDateTime? = null,
    /** F-023: how often Aha backs up by itself, [AutoBackupPeriod.OFF] when it does not. */
    val autoPeriod: AutoBackupPeriod = AutoBackupPeriod.OFF,
    /** True when the last automatic backup failed. */
    val autoFailed: Boolean = false,
)

class GetBackupOverviewUseCase
    @Inject
    constructor(
        private val counter: BackupCounter,
        private val paths: BackupPaths,
        private val settings: BackupSettings,
        private val autoSettings: AutoBackupSettings,
        private val clock: Clock,
        private val zone: ZoneId,
        @DefaultDispatcher private val dispatcher: CoroutineDispatcher,
    ) {
        suspend operator fun invoke(): BackupOverview {
            val counts = withContext(dispatcher) { counter.count(paths.databaseFile) }
            val savedAt =
                settings.preRestoreSnapshotAt
                    .takeIf { it != 0L && paths.preRestoreFile.exists() }
                    ?.let { LocalDateTime.ofInstant(Instant.ofEpochMilli(it), zone) }
            val autoPeriod = autoSettings.period
            val autoFailed = autoPeriod != AutoBackupPeriod.OFF && autoSettings.lastError != null
            val last = settings.lastBackupAt
            if (last == 0L) return BackupOverview(null, null, counts, savedAt, autoPeriod, autoFailed)
            val date = Instant.ofEpochMilli(last).atZone(zone).toLocalDate()
            val today = Instant.ofEpochMilli(clock.nowMillis()).atZone(zone).toLocalDate()
            return BackupOverview(
                date,
                ChronoUnit.DAYS.between(date, today).toInt(),
                counts,
                savedAt,
                autoPeriod,
                autoFailed,
            )
        }
    }

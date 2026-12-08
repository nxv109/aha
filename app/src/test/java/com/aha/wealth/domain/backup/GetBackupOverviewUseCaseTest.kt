package com.aha.wealth.domain.backup

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.aha.wealth.data.backup.BackupCounter
import com.aha.wealth.data.backup.BackupPaths
import com.aha.wealth.domain.lock.MutableClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class GetBackupOverviewUseCaseTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val zone: ZoneId = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 12, 8)
    private val clock = MutableClock(now = today.atTime(15, 30).toInstant(ZoneOffset.UTC).toEpochMilli())
    private val settings = InMemoryBackupSettings()
    private val autoSettings = InMemoryAutoBackupSettings()
    private val database by lazy {
        File(folder.newFolder("databases"), "aha.db").also { file ->
            BundledSQLiteDriver().open(file.absolutePath).use { connection ->
                listOf("platform", "asset", "valuation", "asset_transaction", "goal").forEach {
                    connection.prepare("CREATE TABLE $it (id TEXT)").use { statement -> statement.step() }
                }
                connection.prepare("INSERT INTO platform VALUES ('a'), ('b')").use { it.step() }
                connection.prepare("INSERT INTO asset VALUES ('a'), ('b'), ('c')").use { it.step() }
            }
        }
    }

    private val filesDir by lazy { folder.newFolder("files") }
    private val workDir by lazy { folder.newFolder("work") }

    private fun overview() =
        GetBackupOverviewUseCase(
            BackupCounter(),
            BackupPaths(database, workDir, filesDir),
            settings,
            autoSettings,
            clock,
            zone,
            Dispatchers.Unconfined,
        )

    private fun backedUp(
        date: LocalDate,
        hour: Int = 9,
    ) {
        settings.lastBackupAt = date.atTime(hour, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
    }

    @Test
    fun neverBackedUpHasNoDateAndNoDays() =
        runTest {
            val result = overview()()

            assertNull(result.lastBackupDate)
            assertNull(result.daysAgo)
        }

    @Test
    fun aBackupEarlierTodayIsZeroDaysAgo() =
        runTest {
            backedUp(today, hour = 0)

            val result = overview()()

            assertEquals(today, result.lastBackupDate)
            assertEquals(0, result.daysAgo)
        }

    @Test
    fun daysAreCountedByCalendarDayNotBy24HourSpans() =
        runTest {
            backedUp(today.minusDays(1), hour = 23)

            assertEquals(1, overview()().daysAgo)
        }

    @Test
    fun aBackupFifteenDaysAgoIsFifteenDaysAgo() =
        runTest {
            backedUp(today.minusDays(15))

            val result = overview()()

            assertEquals(today.minusDays(15), result.lastBackupDate)
            assertEquals(15, result.daysAgo)
        }

    @Test
    fun theCountsComeFromTheLiveDatabase() =
        runTest {
            assertEquals(
                BackupCounts(assets = 3, platforms = 2, valuations = 0, transactions = 0, goals = 0),
                overview()().counts,
            )
        }

    @Test
    fun theSelfBackupTimeShowsOnlyWhileTheFileIsThere() =
        runTest {
            settings.preRestoreSnapshotAt = today.atTime(8, 5).toInstant(ZoneOffset.UTC).toEpochMilli()
            assertNull(overview()().preRestoreSavedAt)

            File(filesDir, "pre-restore.db").writeText("x")

            assertEquals(today.atTime(8, 5), overview()().preRestoreSavedAt)
        }

    @Test
    fun aSelfBackupFileWithoutATimeIsNotOffered() =
        runTest {
            File(filesDir, "pre-restore.db").writeText("x")

            assertNull(overview()().preRestoreSavedAt)
        }

    @Test
    fun automaticBackupIsOffByDefaultAndNeverFailed() =
        runTest {
            val overview = overview()()

            assertEquals(AutoBackupPeriod.OFF, overview.autoPeriod)
            assertEquals(false, overview.autoFailed)
        }

    @Test
    fun theAutomaticPeriodIsReportedAsItIs() =
        runTest {
            autoSettings.period = AutoBackupPeriod.MONTHLY

            assertEquals(AutoBackupPeriod.MONTHLY, overview()().autoPeriod)
        }

    @Test
    fun aFailedAutomaticRunIsFlaggedOnlyWhileItIsOn() =
        runTest {
            autoSettings.period = AutoBackupPeriod.WEEKLY
            autoSettings.lastError = AutoBackupError.WRITE_FAILED
            assertEquals(true, overview()().autoFailed)

            autoSettings.period = AutoBackupPeriod.OFF
            assertEquals(false, overview()().autoFailed)
        }

    @Test
    fun theAutomaticStateIsReportedAlongsideAManualBackupDate() =
        runTest {
            backedUp(today)
            autoSettings.period = AutoBackupPeriod.WEEKLY
            autoSettings.lastError = AutoBackupError.KEY_INVALID

            val overview = overview()()

            assertEquals(today, overview.lastBackupDate)
            assertEquals(AutoBackupPeriod.WEEKLY, overview.autoPeriod)
            assertEquals(true, overview.autoFailed)
        }
}

package com.aha.wealth.domain.backup

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.aha.wealth.core.database.AHA_DATABASE_VERSION
import com.aha.wealth.data.backup.BackupCipher
import com.aha.wealth.data.backup.BackupFileFormat
import com.aha.wealth.data.backup.BackupPaths
import com.aha.wealth.data.backup.BackupReadResult
import com.aha.wealth.data.backup.DatabaseSnapshotter
import com.aha.wealth.domain.lock.MutableClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.OutputStream

class ExportBackupUseCaseTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val databaseFile by lazy {
        File(folder.newFolder("databases"), "aha.db").also { file ->
            BundledSQLiteDriver().open(file.absolutePath).use { connection ->
                connection.prepare("CREATE TABLE t (v TEXT)").use { it.step() }
                connection.prepare("INSERT INTO t VALUES ('xin chào')").use { it.step() }
            }
        }
    }
    private val workDir by lazy { folder.newFolder("work") }
    private val storage = FakeBackupStorage()
    private val settings = InMemoryBackupSettings()
    private val clock = MutableClock(now = 1_765_000_000_000L)
    private val format = BackupFileFormat(BackupCipher(iterations = 1_000))
    private val destination = BackupDestination("content://drive/aha-backup-2026-12-08.aha")

    private fun export(db: File = databaseFile) =
        ExportBackupUseCase(
            DatabaseSnapshotter(),
            format,
            storage,
            BackupPaths(db, workDir, workDir),
            settings,
            clock,
            Dispatchers.Unconfined,
        )

    @Test
    fun theFileWrittenOpensWithTheSamePasswordAndHoldsTheDatabase() =
        runTest {
            val result = export()(destination, "mật khẩu 123")

            assertEquals(ExportResult.Saved, result)
            val opened = format.read(ByteArrayInputStream(storage.bytes), "mật khẩu 123") as BackupReadResult.Opened
            assertEquals(AHA_DATABASE_VERSION, opened.header.schemaVersion)
            assertEquals(1_765_000_000_000L, opened.header.createdAt)
            assertEquals("SQLite format 3", String(opened.body, 0, 15, Charsets.US_ASCII))
            assertTrue(String(opened.body, Charsets.UTF_8).contains("xin chào"))
            assertEquals(destination, storage.destination)
        }

    @Test
    fun savingRecordsTheTimeOfTheLastBackup() =
        runTest {
            export()(destination, "12345678")

            assertEquals(1_765_000_000_000L, settings.lastBackupAt)
        }

    @Test
    fun aWriteFailureReportsFailedKeepsTheLastBackupTimeAndLeavesNoTempFile() =
        runTest {
            settings.lastBackupAt = 111L
            storage.failure = IOException("disk full")

            val result = export()(destination, "12345678")

            assertEquals(ExportResult.Failed, result)
            assertEquals(111L, settings.lastBackupAt)
            assertEquals(emptyList<String>(), workDir.list()!!.toList())
        }

    @Test
    fun aSnapshotFailureReportsFailedAndWritesNothing() =
        runTest {
            settings.lastBackupAt = 111L
            val missing = File(folder.root, "no-such-dir/aha.db")

            val result = export(missing)(destination, "12345678")

            assertEquals(ExportResult.Failed, result)
            assertEquals(111L, settings.lastBackupAt)
            assertEquals(0, storage.writes)
            assertEquals(emptyList<String>(), workDir.list()!!.toList())
        }

    @Test
    fun noTempFileIsLeftAfterASuccess() =
        runTest {
            export()(destination, "12345678")

            assertEquals(emptyList<String>(), workDir.list()!!.toList())
        }

    @Test
    fun thePasswordIsNotWrittenInTheClearInTheFile() =
        runTest {
            val password = "đừng-lộ-mật-khẩu"

            export()(destination, password)

            assertFalse(String(storage.bytes, Charsets.ISO_8859_1).contains(password))
        }

    @Test
    fun aPasswordUnderEightCharactersIsRefusedBeforeAnythingIsWritten() =
        runTest {
            try {
                export()(destination, "1234567")
                fail("expected IllegalArgumentException")
            } catch (expected: IllegalArgumentException) {
                assertEquals(0, storage.writes)
            }
        }
}

class InMemoryBackupSettings : BackupSettings {
    override var lastBackupAt: Long = 0L
    override var preRestoreSnapshotAt: Long = 0L
    override var restoreNotice: RestoreNotice? = null
}

class FakeBackupStorage : BackupStorage {
    var failure: IOException? = null
    var writes = 0
    var destination: BackupDestination? = null
    var bytes: ByteArray = ByteArray(0)
    var displayName: String? = null

    override fun write(
        destination: BackupDestination,
        block: (OutputStream) -> Unit,
    ) {
        writes++
        failure?.let { throw it }
        this.destination = destination
        bytes = ByteArrayOutputStream().also(block).toByteArray()
    }

    /** What [source] reads, by destination text. */
    val files = mutableMapOf<String, ByteArray>()

    override fun source(destination: BackupDestination): BackupSource =
        BackupSource {
            ByteArrayInputStream(files[destination.value] ?: throw IOException("no such file"))
        }

    override fun displayName(destination: BackupDestination): String? = displayName
}

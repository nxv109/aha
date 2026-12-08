package com.aha.wealth.core.security

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import com.aha.wealth.domain.backup.AutoBackupError
import com.aha.wealth.domain.backup.AutoBackupPeriod
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** F-023: the automatic-backup keys live in the device file under the spec's names. */
@RunWith(RobolectricTestRunner::class)
class DeviceSettingsStoreAutoBackupTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val prefs = context.getSharedPreferences("aha_device", Context.MODE_PRIVATE)

    @Test
    fun everythingStartsOffAndEmpty() {
        val store = DeviceSettingsStore(context)

        assertNull(store.treeUri)
        assertEquals(AutoBackupPeriod.OFF, store.period)
        assertNull(store.sealedPassword)
        assertEquals(0L, store.lastAt)
        assertNull(store.lastError)
    }

    @Test
    fun theValuesSurviveANewInstanceUnderTheSpecKeys() {
        DeviceSettingsStore(context).apply {
            treeUri = "content://tree/backups"
            period = AutoBackupPeriod.MONTHLY
            sealedPassword = "c2VhbGVk"
            lastAt = 1_765_000_000_000L
            lastError = AutoBackupError.KEY_INVALID
        }

        val again = DeviceSettingsStore(context)
        assertEquals("content://tree/backups", again.treeUri)
        assertEquals(AutoBackupPeriod.MONTHLY, again.period)
        assertEquals("c2VhbGVk", again.sealedPassword)
        assertEquals(1_765_000_000_000L, again.lastAt)
        assertEquals(AutoBackupError.KEY_INVALID, again.lastError)

        assertEquals("content://tree/backups", prefs.getString("auto_backup_tree_uri", null))
        assertEquals("MONTHLY", prefs.getString("auto_backup_period", null))
        assertEquals("c2VhbGVk", prefs.getString("auto_backup_password", null))
        assertEquals(1_765_000_000_000L, prefs.getLong("auto_backup_last_at", -1))
        assertEquals("KEY_INVALID", prefs.getString("auto_backup_last_error", null))
    }

    @Test
    fun nullClearsTheOptionalValues() {
        DeviceSettingsStore(context).apply {
            treeUri = "content://tree/backups"
            sealedPassword = "c2VhbGVk"
            lastError = AutoBackupError.WRITE_FAILED
        }

        DeviceSettingsStore(context).apply {
            treeUri = null
            sealedPassword = null
            lastError = null
        }

        val again = DeviceSettingsStore(context)
        assertNull(again.treeUri)
        assertNull(again.sealedPassword)
        assertNull(again.lastError)
    }

    @Test
    fun aRunWrittenThroughAnotherInstanceIsHeardAndOtherKeysAreNot() =
        runTest {
            val screen = DeviceSettingsStore(context)
            val job = DeviceSettingsStore(context)

            screen.lastRunChanges.test {
                job.lastAt = 1_765_000_000_000L
                awaitItem()
                job.lastError = AutoBackupError.WRITE_FAILED
                awaitItem()
                job.lastError = null
                awaitItem()

                job.treeUri = "content://tree/backups"
                job.period = AutoBackupPeriod.WEEKLY
                expectNoEvents()
            }
        }

    @Test
    fun anUnknownStoredPeriodOrErrorReadsAsOffAndNone() {
        prefs
            .edit()
            .putString("auto_backup_period", "DAILY")
            .putString("auto_backup_last_error", "BOOM")
            .commit()

        val store = DeviceSettingsStore(context)

        assertEquals(AutoBackupPeriod.OFF, store.period)
        assertNull(store.lastError)
    }
}

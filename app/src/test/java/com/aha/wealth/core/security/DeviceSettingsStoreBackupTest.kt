package com.aha.wealth.core.security

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** F-017: the backup keys live beside the lock keys, in the device file that a backup never carries. */
@RunWith(RobolectricTestRunner::class)
class DeviceSettingsStoreBackupTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun lastBackupAtStartsAtZeroAndSurvivesANewInstance() {
        assertEquals(0L, DeviceSettingsStore(context).lastBackupAt)

        DeviceSettingsStore(context).lastBackupAt = 1_765_000_000_000L

        assertEquals(1_765_000_000_000L, DeviceSettingsStore(context).lastBackupAt)
    }

    @Test
    fun lastBackupAtIsStoredInTheDeviceFileUnderTheSpecKey() {
        DeviceSettingsStore(context).lastBackupAt = 42L

        val prefs = context.getSharedPreferences("aha_device", Context.MODE_PRIVATE)

        assertEquals(42L, prefs.getLong("last_backup_at", -1))
    }
}

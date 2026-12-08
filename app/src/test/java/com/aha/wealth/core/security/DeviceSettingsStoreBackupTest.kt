package com.aha.wealth.core.security

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.aha.wealth.domain.backup.RestoreNotice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

    @Test
    fun preRestoreSnapshotAtStartsAtZeroAndSurvivesANewInstance() {
        assertEquals(0L, DeviceSettingsStore(context).preRestoreSnapshotAt)

        DeviceSettingsStore(context).preRestoreSnapshotAt = 99L

        assertEquals(99L, DeviceSettingsStore(context).preRestoreSnapshotAt)
        assertEquals(
            99L,
            context.getSharedPreferences("aha_device", Context.MODE_PRIVATE).getLong("pre_restore_snapshot_at", -1),
        )
    }

    @Test
    fun theRestoreNoticeSurvivesANewInstanceInBothKindsAndClearsWithNull() {
        assertNull(DeviceSettingsStore(context).restoreNotice)

        DeviceSettingsStore(context).restoreNotice = RestoreNotice.Restored("aha: backup (1).aha")
        assertEquals(RestoreNotice.Restored("aha: backup (1).aha"), DeviceSettingsStore(context).restoreNotice)

        DeviceSettingsStore(context).restoreNotice = RestoreNotice.Undone
        assertEquals(RestoreNotice.Undone, DeviceSettingsStore(context).restoreNotice)

        DeviceSettingsStore(context).restoreNotice = null
        assertNull(DeviceSettingsStore(context).restoreNotice)
    }
}

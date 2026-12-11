package com.aha.wealth.core.security

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.aha.wealth.domain.lock.AutoLock
import com.aha.wealth.domain.lock.PinRecord
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DeviceSettingsStoreTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun newStore() = DeviceSettingsStore(context)

    @Test
    fun startsWithTheSpecDefaults() {
        val store = newStore()

        assertNull(store.pin)
        assertFalse(store.biometricEnabled)
        assertEquals(AutoLock.ONE_MINUTE, store.autoLock)
        assertEquals(0, store.failedAttempts)
        assertEquals(0L, store.lockoutUntil)
        assertEquals(0L, store.lockSetupAt)
        assertTrue(store.lockEnabled)
    }

    @Test
    fun everyFieldSurvivesANewInstance() {
        newStore().apply {
            pin = PinRecord(hash = byteArrayOf(1, 2, 3), salt = byteArrayOf(9, 8, 7), iterations = 12_345)
            biometricEnabled = true
            autoLock = AutoLock.FIVE_MINUTES
            failedAttempts = 6
            lockoutUntil = 123_456_789L
            lockSetupAt = 42L
            lockEnabled = false
        }

        val reopened = newStore()

        assertArrayEquals(byteArrayOf(1, 2, 3), reopened.pin!!.hash)
        assertArrayEquals(byteArrayOf(9, 8, 7), reopened.pin!!.salt)
        assertEquals(12_345, reopened.pin!!.iterations)
        assertTrue(reopened.biometricEnabled)
        assertEquals(AutoLock.FIVE_MINUTES, reopened.autoLock)
        assertEquals(6, reopened.failedAttempts)
        assertEquals(123_456_789L, reopened.lockoutUntil)
        assertEquals(42L, reopened.lockSetupAt)
        assertFalse(reopened.lockEnabled)
    }

    @Test
    fun usesItsOwnPreferencesFileApartFromTheDatabase() {
        newStore().failedAttempts = 3

        val prefs = context.getSharedPreferences("aha_device", Context.MODE_PRIVATE)

        assertEquals(3, prefs.getInt("failed_attempts", -1))
    }

    @Test
    fun anUnknownAutoLockValueFallsBackToTheDefault() {
        context
            .getSharedPreferences("aha_device", Context.MODE_PRIVATE)
            .edit()
            .putString("auto_lock", "NEVER")
            .commit()

        assertEquals(AutoLock.ONE_MINUTE, newStore().autoLock)
    }
}

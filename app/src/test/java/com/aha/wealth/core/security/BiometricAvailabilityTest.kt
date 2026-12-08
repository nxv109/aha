package com.aha.wealth.core.security

import androidx.biometric.BiometricManager
import org.junit.Assert.assertEquals
import org.junit.Test

/** L9: only a strong sensor with a fingerprint enrolled counts; everything else is "no hardware" or "not enrolled". */
class BiometricAvailabilityTest {
    @Test
    fun successIsAvailable() {
        assertEquals(BiometricStatus.Available, biometricStatusOf(BiometricManager.BIOMETRIC_SUCCESS))
    }

    @Test
    fun aSensorWithNothingEnrolledIsNotEnrolled() {
        assertEquals(BiometricStatus.NotEnrolled, biometricStatusOf(BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED))
    }

    @Test
    fun everyOtherAnswerIsNoHardware() {
        listOf(
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE,
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE,
            BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED,
            BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED,
            BiometricManager.BIOMETRIC_STATUS_UNKNOWN,
        ).forEach { assertEquals("code $it", BiometricStatus.NoHardware, biometricStatusOf(it)) }
    }
}

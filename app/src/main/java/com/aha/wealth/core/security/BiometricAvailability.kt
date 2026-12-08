package com.aha.wealth.core.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** What the phone can do for L9: no strong sensor, a sensor with no fingerprint enrolled, or ready to use. */
enum class BiometricStatus { NoHardware, NotEnrolled, Available }

interface BiometricAvailability {
    fun status(): BiometricStatus
}

internal fun biometricStatusOf(canAuthenticate: Int): BiometricStatus =
    when (canAuthenticate) {
        BiometricManager.BIOMETRIC_SUCCESS -> BiometricStatus.Available
        BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricStatus.NotEnrolled
        else -> BiometricStatus.NoHardware
    }

/** L9: only `BIOMETRIC_STRONG`; the phone's screen lock (`DEVICE_CREDENTIAL`) cannot stand in for the app's PIN. */
class AndroidBiometricAvailability @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : BiometricAvailability {
    override fun status() = biometricStatusOf(BiometricManager.from(context).canAuthenticate(BIOMETRIC_STRONG))
}

package com.aha.wealth.domain.lock

import javax.inject.Inject

class TurnOffLockUseCase @Inject constructor(
    private val settings: DeviceSettings,
    private val verifyPin: VerifyPinUseCase,
) {
    /**
     * L12: checks [pin] like the lock screen does (a wrong one counts toward L4) and, only if it is right, turns the
     * lock and the fingerprint off. The stored PIN stays, so turning the lock back on needs nothing new.
     */
    suspend operator fun invoke(pin: String): VerifyResult {
        val result = verifyPin(pin)
        if (result == VerifyResult.Success) {
            settings.lockEnabled = false
            settings.biometricEnabled = false
        }
        return result
    }
}

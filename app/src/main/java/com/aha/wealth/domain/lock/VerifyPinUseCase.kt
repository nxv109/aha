package com.aha.wealth.domain.lock

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.DefaultDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import javax.inject.Inject

class VerifyPinUseCase @Inject constructor(
    private val settings: DeviceSettings,
    private val hasher: PinHasher,
    private val clock: Clock,
    @DefaultDispatcher private val dispatcher: CoroutineDispatcher,
) {
    /** L4: checks [pin] unless the pad is locked, and records the outcome so a lockout outlives the process. */
    suspend operator fun invoke(pin: String): VerifyResult {
        val lockedUntil = settings.lockoutUntil
        val before = clock.nowMillis()
        if (lockedUntil > before) return VerifyResult.LockedOut(lockedUntil - before)

        val record = checkNotNull(settings.pin) { "No PIN has been set" }
        val matches =
            withContext(dispatcher) {
                MessageDigest.isEqual(record.hash, hasher.hash(pin, record.salt, record.iterations))
            }
        if (matches) {
            settings.failedAttempts = 0
            settings.lockoutUntil = 0
            return VerifyResult.Success
        }

        val failed = settings.failedAttempts + 1
        val lock = LockoutPolicy.lockMillis(failed)
        settings.failedAttempts = failed
        settings.lockoutUntil = if (lock > 0) clock.nowMillis() + lock else 0
        return VerifyResult.Wrong(failed, lock)
    }
}

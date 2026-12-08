package com.aha.wealth.domain.lock

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.DefaultDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject

class SetPinUseCase @Inject constructor(
    private val settings: DeviceSettings,
    private val hasher: PinHasher,
    private val clock: Clock,
    @DefaultDispatcher private val dispatcher: CoroutineDispatcher,
) {
    /** L3, L11: stores a salted hash of [pin]; `lock_setup_at` is written only the first time. */
    suspend operator fun invoke(pin: String) {
        require(PinRules.isValid(pin)) { "A PIN is exactly ${PinRules.LENGTH} digits" }
        val salt = hasher.newSalt()
        val iterations = hasher.iterations
        val hash = withContext(dispatcher) { hasher.hash(pin, salt, iterations) }
        settings.pin = PinRecord(hash, salt, iterations)
        settings.failedAttempts = 0
        settings.lockoutUntil = 0
        if (settings.lockSetupAt == 0L) settings.lockSetupAt = clock.nowMillis()
    }
}

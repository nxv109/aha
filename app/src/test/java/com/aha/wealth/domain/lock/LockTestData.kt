package com.aha.wealth.domain.lock

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.security.Pbkdf2PinHasher

/** Few rounds: the tests check behavior, not the cost of PBKDF2. */
fun fastHasher(iterations: Int = 10) = Pbkdf2PinHasher(iterations)

class MutableClock(
    var now: Long = 1_000_000L,
) : Clock {
    override fun nowMillis(): Long = now
}

class InMemoryDeviceSettings : DeviceSettings {
    override var pin: PinRecord? = null
    override var biometricEnabled: Boolean = false
    override var autoLock: AutoLock = AutoLock.ONE_MINUTE
    override var failedAttempts: Int = 0
    override var lockoutUntil: Long = 0
    override var lockSetupAt: Long = 0
    override var lockEnabled: Boolean = true
}

class FakeMonotonicClock(
    var now: Long = 0L,
) : MonotonicClock {
    override fun elapsedMillis(): Long = now
}

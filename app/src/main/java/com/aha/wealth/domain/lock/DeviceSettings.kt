package com.aha.wealth.domain.lock

/**
 * Lock state that belongs to this device only. It is not in the database, so it never travels in a backup (F-017 B6).
 * Every setter writes through at once, so a lockout survives the process dying.
 */
interface DeviceSettings {
    var pin: PinRecord?
    var biometricEnabled: Boolean
    var autoLock: AutoLock

    /** Consecutive wrong PINs (L4). */
    var failedAttempts: Int

    /** Epoch ms until which the PIN pad is locked; 0 means not locked (L4). */
    var lockoutUntil: Long

    /** Epoch ms of the first PIN setup; 0 until then (L11). */
    var lockSetupAt: Long

    /** False once the owner turned the lock off with the current PIN (L12); the PIN itself is kept. */
    var lockEnabled: Boolean
}

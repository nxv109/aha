package com.aha.wealth.domain.lock

import org.junit.Assert.assertEquals
import org.junit.Test

class AppLockManagerTest {
    private val settings = InMemoryDeviceSettings()

    private fun manager(policy: LockStartPolicy = ProcessStartLockPolicy()) = AppLockManager(settings, policy)

    private fun givenPin() {
        settings.pin = PinRecord(byteArrayOf(1), byteArrayOf(2), iterations = 1)
    }

    @Test
    fun aNewProcessWithoutAPinNeedsSetup() {
        assertEquals(AppLockState.NeedsSetup, manager().state.value)
    }

    @Test
    fun aNewProcessWithAPinIsLocked() {
        givenPin()

        assertEquals(AppLockState.Locked, manager().state.value)
    }

    @Test
    fun settingTheFirstPinOpensTheApp() {
        val manager = manager()

        manager.onPinSet()

        assertEquals(AppLockState.Unlocked, manager.state.value)
    }

    @Test
    fun theRightPinOnTheLockScreenOpensTheApp() {
        givenPin()
        val manager = manager()

        manager.onUnlocked()

        assertEquals(AppLockState.Unlocked, manager.state.value)
    }

    @Test
    fun theStartPolicyDecidesTheStartingState() {
        val alwaysOpen =
            object : LockStartPolicy {
                override fun initialState(hasPin: Boolean) = AppLockState.Unlocked
            }

        assertEquals(AppLockState.Unlocked, manager(alwaysOpen).state.value)
    }
}

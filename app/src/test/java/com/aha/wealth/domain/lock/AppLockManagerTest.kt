package com.aha.wealth.domain.lock

import org.junit.Assert.assertEquals
import org.junit.Test

class AppLockManagerTest {
    private val settings = InMemoryDeviceSettings()
    private val monotonic = FakeMonotonicClock()
    private val externalFlow = ExternalFlowGuard()

    private fun manager(policy: LockStartPolicy = ProcessStartLockPolicy()) =
        AppLockManager(settings, policy, monotonic, externalFlow)

    private fun givenPin() {
        settings.pin = PinRecord(byteArrayOf(1), byteArrayOf(2), iterations = 1)
    }

    private val alwaysOpen =
        object : LockStartPolicy {
            override fun initialState(
                hasPin: Boolean,
                lockEnabled: Boolean,
            ) = AppLockState.Unlocked
        }

    /** An unlocked app that leaves the screen, stays away [awayMillis] and comes back. */
    private fun AppLockManager.leaveAndReturn(
        awayMillis: Long,
        changingConfigurations: Boolean = false,
    ) {
        onStop(changingConfigurations)
        monotonic.now += awayMillis
        onStart()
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
        assertEquals(AppLockState.Unlocked, manager(alwaysOpen).state.value)
    }

    @Test
    fun comingBackAfterAMinuteLocksTheApp() {
        val manager = manager(alwaysOpen)

        manager.leaveAndReturn(awayMillis = 60_000)

        assertEquals(AppLockState.Locked, manager.state.value)
    }

    @Test
    fun comingBackWithinAMinuteLeavesTheAppOpen() {
        val manager = manager(alwaysOpen)

        manager.leaveAndReturn(awayMillis = 59_999)

        assertEquals(AppLockState.Unlocked, manager.state.value)
    }

    @Test
    fun theChosenAutoLockTimeIsReadWhenTheAppComesBack() {
        val manager = manager(alwaysOpen)
        settings.autoLock = AutoLock.FIVE_MINUTES

        manager.leaveAndReturn(awayMillis = 120_000)
        assertEquals(AppLockState.Unlocked, manager.state.value)

        manager.leaveAndReturn(awayMillis = 300_000)
        assertEquals(AppLockState.Locked, manager.state.value)
    }

    @Test
    fun immediateLocksOnTheVeryNextReturn() {
        val manager = manager(alwaysOpen)
        settings.autoLock = AutoLock.IMMEDIATE

        manager.leaveAndReturn(awayMillis = 0)

        assertEquals(AppLockState.Locked, manager.state.value)
    }

    @Test
    fun timeSpentInAnExternalFlowDoesNotCountAsBackground() {
        val manager = manager(alwaysOpen)

        externalFlow.begin()
        manager.onStop(changingConfigurations = false)
        monotonic.now += 120_000
        manager.onStart()
        externalFlow.end()

        assertEquals(AppLockState.Unlocked, manager.state.value)
    }

    @Test
    fun anExternalFlowThatEndedBeforeTheAppLeftNoLongerProtectsIt() {
        val manager = manager(alwaysOpen)
        externalFlow.begin()
        externalFlow.end()

        manager.leaveAndReturn(awayMillis = 60_000)

        assertEquals(AppLockState.Locked, manager.state.value)
    }

    @Test
    fun aRotationIsNotLeavingTheAppEvenWithImmediate() {
        val manager = manager(alwaysOpen)
        settings.autoLock = AutoLock.IMMEDIATE

        manager.leaveAndReturn(awayMillis = 10, changingConfigurations = true)

        assertEquals(AppLockState.Unlocked, manager.state.value)
    }

    @Test
    fun aFirstStartWithoutAStopChangesNothing() {
        val manager = manager(alwaysOpen)

        manager.onStart()

        assertEquals(AppLockState.Unlocked, manager.state.value)
    }

    @Test
    fun anAppThatIsAlreadyLockedOrNeedsSetupStaysThatWay() {
        givenPin()
        val locked = manager()
        locked.leaveAndReturn(awayMillis = 600_000)
        assertEquals(AppLockState.Locked, locked.state.value)

        settings.pin = null
        val needsSetup = manager()
        needsSetup.leaveAndReturn(awayMillis = 600_000)
        assertEquals(AppLockState.NeedsSetup, needsSetup.state.value)
    }

    @Test
    fun anUnlockedAppIsOnlyLockedByAFreshAbsence() {
        val manager = manager(alwaysOpen)
        manager.leaveAndReturn(awayMillis = 60_000)
        manager.onUnlocked()

        manager.onStart()

        assertEquals(AppLockState.Unlocked, manager.state.value)
    }

    @Test
    fun aNewProcessWithTheLockTurnedOffOpensTheApp() {
        givenPin()
        settings.lockEnabled = false

        assertEquals(AppLockState.Unlocked, manager().state.value)
    }

    @Test
    fun turningTheLockOffStillNeedsAPinBeforeTheFirstOpen() {
        settings.lockEnabled = false

        assertEquals(AppLockState.NeedsSetup, manager().state.value)
    }

    @Test
    fun withTheLockTurnedOffLeavingTheAppForAnHourDoesNotLock() {
        givenPin()
        settings.lockEnabled = false
        val manager = manager(alwaysOpen)

        manager.leaveAndReturn(awayMillis = 3_600_000L)

        assertEquals(AppLockState.Unlocked, manager.state.value)
    }

    @Test
    fun turningTheLockBackOnLocksAgainOnTheNextLongAbsence() {
        givenPin()
        settings.lockEnabled = false
        val manager = manager(alwaysOpen)
        settings.lockEnabled = true

        manager.leaveAndReturn(awayMillis = 61_000L)

        assertEquals(AppLockState.Locked, manager.state.value)
    }
}

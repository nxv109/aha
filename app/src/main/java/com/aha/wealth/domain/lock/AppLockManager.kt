package com.aha.wealth.domain.lock

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Holds whether the app is open, and for whom. The gate in `MainActivity` shows a screen for each state. */
@Singleton
class AppLockManager @Inject constructor(
    private val settings: DeviceSettings,
    policy: LockStartPolicy,
    private val monotonicClock: MonotonicClock,
    private val externalFlow: ExternalFlowGuard,
) {
    private val _state =
        MutableStateFlow(policy.initialState(hasPin = settings.pin != null, lockEnabled = settings.lockEnabled))
    val state: StateFlow<AppLockState> = _state.asStateFlow()

    private var stoppedAt: Long? = null
    private var stoppedInExternalFlow = false

    /** The first-time PIN was stored: the owner has just typed it, so the app opens. */
    fun onPinSet() {
        _state.value = AppLockState.Unlocked
    }

    /** `MainActivity.onStop`. A rotation is not leaving the app, so [changingConfigurations] is not counted. */
    fun onStop(changingConfigurations: Boolean) {
        if (changingConfigurations) return
        stoppedAt = monotonicClock.elapsedMillis()
        stoppedInExternalFlow = externalFlow.inProgress
    }

    /** `MainActivity.onStart`: locks again when the app was away for the auto-lock time (L5), unless the lock is off (L12). */
    fun onStart() {
        val at = stoppedAt ?: return
        stoppedAt = null
        if (_state.value != AppLockState.Unlocked || stoppedInExternalFlow || !settings.lockEnabled) return
        if (AutoLockPolicy.shouldLock(settings.autoLock, monotonicClock.elapsedMillis() - at)) {
            _state.value = AppLockState.Locked
        }
    }

    /** The right PIN was typed on the lock screen. */
    fun onUnlocked() {
        _state.value = AppLockState.Unlocked
    }
}

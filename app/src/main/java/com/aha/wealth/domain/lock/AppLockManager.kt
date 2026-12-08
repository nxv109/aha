package com.aha.wealth.domain.lock

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Holds whether the app is open, and for whom. The gate in `MainActivity` shows a screen for each state. */
@Singleton
class AppLockManager @Inject constructor(
    settings: DeviceSettings,
    policy: LockStartPolicy,
) {
    private val _state = MutableStateFlow(policy.initialState(hasPin = settings.pin != null))
    val state: StateFlow<AppLockState> = _state.asStateFlow()

    /** The first-time PIN was stored: the owner has just typed it, so the app opens. */
    fun onPinSet() {
        _state.value = AppLockState.Unlocked
    }

    /** The right PIN was typed on the lock screen. */
    fun onUnlocked() {
        _state.value = AppLockState.Unlocked
    }
}

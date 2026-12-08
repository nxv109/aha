package com.aha.wealth.presentation.lock

import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.security.BiometricAvailability
import com.aha.wealth.core.security.BiometricResult
import com.aha.wealth.core.security.BiometricStatus
import com.aha.wealth.domain.lock.DeviceSettings
import com.aha.wealth.domain.lock.PinEntry
import com.aha.wealth.domain.lock.VerifyPinUseCase
import com.aha.wealth.domain.lock.VerifyResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val TICK_MS = 1_000L

/** L2 and L4: the PIN pad of the lock screen, and the countdown of a lockout, which a rebuilt screen picks up again. */
@HiltViewModel
class UnlockViewModel @Inject constructor(
    private val verifyPin: VerifyPinUseCase,
    private val settings: DeviceSettings,
    private val clock: Clock,
    availability: BiometricAvailability,
    private val biometric: BiometricPromptLauncher,
) : ViewModel() {
    private val _uiState =
        MutableStateFlow(
            UnlockUiState(
                biometricAvailable = settings.biometricEnabled && availability.status() == BiometricStatus.Available,
            ),
        )
    val uiState: StateFlow<UnlockUiState> = _uiState.asStateFlow()

    private var entry = PinEntry()
    private var verifying = false
    private var countdown: Job? = null
    private var prompting = false
    private var closePrompt: (() -> Unit)? = null

    init {
        startCountdownIfLocked()
    }

    fun onDigit(digit: Int) {
        if (!canType()) return
        entry = entry.add(digit)
        _uiState.update { it.copy(entered = entry.length) }
        if (entry.isComplete) verify()
    }

    fun onDelete() {
        if (!canType()) return
        entry = entry.delete()
        _uiState.update { it.copy(entered = entry.length) }
    }

    /**
     * L9: opens the fingerprint prompt, unless it is not offered, the pad is locked (L4) or it is already open. A
     * fingerprint the system does not recognise never reaches here, so it counts for nothing.
     */
    fun onBiometric(activity: FragmentActivity) {
        val state = _uiState.value
        if (!state.biometricAvailable || state.lockedSeconds > 0 || state.isUnlocked || prompting) return
        prompting = true
        closePrompt =
            biometric.authenticate(activity) { result ->
                prompting = false
                if (result == BiometricResult.Success) unlockWithFingerprint()
            }
    }

    /** The screen is going away (or the activity is being rebuilt): close a prompt that is still open. */
    fun cancelBiometric() {
        closePrompt?.invoke()
    }

    private fun unlockWithFingerprint() {
        if (_uiState.value.lockedSeconds > 0) return
        settings.failedAttempts = 0
        _uiState.update { it.copy(message = null, isUnlocked = true) }
    }

    private fun canType() = _uiState.value.let { !it.isUnlocked && it.lockedSeconds == 0 } && !verifying

    private fun verify() {
        val pin = entry.digits
        entry = PinEntry()
        verifying = true
        _uiState.update { it.copy(entered = 0) }
        viewModelScope.launch {
            when (val result = verifyPin(pin)) {
                VerifyResult.Success -> {
                    _uiState.update { it.copy(message = null, isUnlocked = true) }
                }

                is VerifyResult.LockedOut -> {
                    startCountdownIfLocked()
                }

                is VerifyResult.Wrong -> {
                    _uiState.update {
                        it.copy(
                            message =
                                if (result.lockedForMillis >
                                    0
                                ) {
                                    null
                                } else {
                                    UnlockMessage.AttemptsLeft(result.attemptsLeft)
                                },
                            errorCount = it.errorCount + 1,
                        )
                    }
                    startCountdownIfLocked()
                }
            }
            verifying = false
        }
    }

    private fun remainingMillis() = (settings.lockoutUntil - clock.nowMillis()).coerceAtLeast(0)

    private fun seconds(millis: Long) = ((millis + TICK_MS - 1) / TICK_MS).toInt()

    private fun startCountdownIfLocked() {
        val remaining = remainingMillis()
        if (remaining <= 0) return
        _uiState.update { it.copy(lockedSeconds = seconds(remaining), message = null) }
        countdown?.cancel()
        countdown =
            viewModelScope.launch {
                while (true) {
                    delay(TICK_MS)
                    val left = remainingMillis()
                    if (left <= 0) {
                        _uiState.update { it.copy(lockedSeconds = 0, message = UnlockMessage.Wrong) }
                        break
                    }
                    _uiState.update { it.copy(lockedSeconds = seconds(left)) }
                }
            }
    }
}

package com.aha.wealth.presentation.lock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.common.Clock
import com.aha.wealth.domain.lock.DeviceSettings
import com.aha.wealth.domain.lock.PinEntry
import com.aha.wealth.domain.lock.SetPinUseCase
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

/**
 * L3: the current PIN is checked with [VerifyPinUseCase], so a wrong one counts toward L4 with the same counter as
 * the lock screen; then the new PIN is typed twice and stored with [SetPinUseCase] (fresh salt, L11 kept).
 */
@HiltViewModel
class ChangePinViewModel @Inject constructor(
    private val verifyPin: VerifyPinUseCase,
    private val setPin: SetPinUseCase,
    private val settings: DeviceSettings,
    private val clock: Clock,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ChangePinUiState())
    val uiState: StateFlow<ChangePinUiState> = _uiState.asStateFlow()

    private var entry = PinEntry()
    private var newPin: String? = null
    private var busy = false
    private var countdown: Job? = null

    init {
        startCountdownIfLocked()
    }

    fun onDigit(digit: Int) {
        if (!canType()) return
        entry = entry.add(digit)
        _uiState.update { it.copy(entered = entry.length) }
        if (entry.isComplete) onEntryComplete()
    }

    fun onDelete() {
        if (!canType()) return
        entry = entry.delete()
        _uiState.update { it.copy(entered = entry.length) }
    }

    private fun canType() = _uiState.value.let { !it.isDone && it.lockedSeconds == 0 } && !busy

    private fun onEntryComplete() {
        val typed = entry.digits
        entry = PinEntry()
        when (_uiState.value.step) {
            ChangePinStep.CURRENT -> {
                verifyCurrent(typed)
            }

            ChangePinStep.NEW -> {
                newPin = typed
                _uiState.update { it.copy(step = ChangePinStep.CONFIRM, entered = 0, mismatch = false) }
            }

            ChangePinStep.CONFIRM -> {
                confirm(typed)
            }
        }
    }

    private fun verifyCurrent(pin: String) {
        busy = true
        _uiState.update { it.copy(entered = 0) }
        viewModelScope.launch {
            when (val result = verifyPin(pin)) {
                VerifyResult.Success -> {
                    _uiState.update { it.copy(step = ChangePinStep.NEW, message = null) }
                }

                is VerifyResult.LockedOut -> {
                    startCountdownIfLocked()
                }

                is VerifyResult.Wrong -> {
                    val locked = result.lockedForMillis > 0
                    _uiState.update {
                        it.copy(
                            message = if (locked) null else UnlockMessage.AttemptsLeft(result.attemptsLeft),
                            errorCount = it.errorCount + 1,
                        )
                    }
                    startCountdownIfLocked()
                }
            }
            busy = false
        }
    }

    private fun confirm(typed: String) {
        if (typed != newPin) {
            newPin = null
            _uiState.update {
                it.copy(step = ChangePinStep.NEW, entered = 0, mismatch = true, errorCount = it.errorCount + 1)
            }
            return
        }
        busy = true
        _uiState.update { it.copy(entered = 0) }
        viewModelScope.launch {
            setPin(typed)
            newPin = null
            busy = false
            _uiState.update { it.copy(isDone = true) }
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

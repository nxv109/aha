package com.aha.wealth.presentation.lock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.common.Clock
import com.aha.wealth.domain.lock.DeviceSettings
import com.aha.wealth.domain.lock.PinEntry
import com.aha.wealth.domain.lock.TurnOffLockUseCase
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
 * L12: the current PIN goes to [TurnOffLockUseCase], which counts a wrong one toward L4 with the same counter as the
 * lock screen. Only the right PIN finishes the screen; backing out leaves the lock on.
 */
@HiltViewModel
class TurnOffLockViewModel @Inject constructor(
    private val turnOffLock: TurnOffLockUseCase,
    private val settings: DeviceSettings,
    private val clock: Clock,
) : ViewModel() {
    private val _uiState = MutableStateFlow(TurnOffLockUiState())
    val uiState: StateFlow<TurnOffLockUiState> = _uiState.asStateFlow()

    private var entry = PinEntry()
    private var busy = false
    private var countdown: Job? = null

    init {
        startCountdownIfLocked()
    }

    fun onDigit(digit: Int) {
        if (!canType()) return
        entry = entry.add(digit)
        _uiState.update { it.copy(entered = entry.length) }
        if (entry.isComplete) check(entry.digits)
    }

    fun onDelete() {
        if (!canType()) return
        entry = entry.delete()
        _uiState.update { it.copy(entered = entry.length) }
    }

    private fun canType() = _uiState.value.let { !it.isDone && it.lockedSeconds == 0 } && !busy

    private fun check(pin: String) {
        entry = PinEntry()
        busy = true
        _uiState.update { it.copy(entered = 0) }
        viewModelScope.launch {
            when (val result = turnOffLock(pin)) {
                VerifyResult.Success -> {
                    _uiState.update { it.copy(isDone = true, message = null) }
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

package com.aha.wealth.presentation.lock

import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.security.BiometricAvailability
import com.aha.wealth.core.security.BiometricResult
import com.aha.wealth.core.security.BiometricStatus
import com.aha.wealth.domain.lock.DeviceSettings
import com.aha.wealth.domain.lock.PinEntry
import com.aha.wealth.domain.lock.SetPinUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** L1: the PIN is typed twice; the first entry waits in memory until the second one matches it. */
@HiltViewModel
class SetPinViewModel @Inject constructor(
    private val setPin: SetPinUseCase,
    private val settings: DeviceSettings,
    private val availability: BiometricAvailability,
    private val biometric: BiometricPromptLauncher,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SetPinUiState())
    val uiState: StateFlow<SetPinUiState> = _uiState.asStateFlow()

    private var entry = PinEntry()
    private var first: String? = null
    private var saving = false
    private var prompting = false
    private var closePrompt: (() -> Unit)? = null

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

    fun onReset() {
        if (!canType()) return
        startOver()
        _uiState.update { it.copy(step = SetPinStep.ENTER, entered = 0, mismatch = false, errorCount = 0) }
    }

    /** "Để sau": the app opens with the fingerprint left off. */
    fun onFingerprintLater() {
        _uiState.update { it.copy(offerFingerprint = false, isDone = true) }
    }

    /** "Bật": only a fingerprint the system recognises switches it on; any other end leaves it off, with no error. */
    fun onFingerprintEnable(activity: FragmentActivity) {
        if (!_uiState.value.offerFingerprint || prompting) return
        prompting = true
        closePrompt =
            biometric.authenticate(activity) { result ->
                prompting = false
                if (result == BiometricResult.Success) settings.biometricEnabled = true
                _uiState.update { it.copy(offerFingerprint = false, isDone = true) }
            }
    }

    /** The screen is going away (or the activity is being rebuilt): close a prompt that is still open. */
    fun cancelBiometric() {
        closePrompt?.invoke()
    }

    private fun canType() = _uiState.value.let { !it.isDone && !it.offerFingerprint } && !saving

    private fun onEntryComplete() {
        val typed = entry.digits
        entry = PinEntry()
        val firstEntry = first
        when {
            firstEntry == null -> {
                first = typed
                _uiState.update { it.copy(step = SetPinStep.CONFIRM, entered = 0, mismatch = false) }
            }

            firstEntry == typed -> {
                save(typed)
            }

            else -> {
                startOver()
                _uiState.update {
                    it.copy(step = SetPinStep.ENTER, entered = 0, mismatch = true, errorCount = it.errorCount + 1)
                }
            }
        }
    }

    private fun save(pin: String) {
        saving = true
        _uiState.update { it.copy(entered = 0) }
        viewModelScope.launch {
            setPin(pin)
            first = null
            saving = false
            val offer = availability.status() == BiometricStatus.Available
            _uiState.update { it.copy(offerFingerprint = offer, isDone = !offer) }
        }
    }

    private fun startOver() {
        first = null
        entry = PinEntry()
    }
}

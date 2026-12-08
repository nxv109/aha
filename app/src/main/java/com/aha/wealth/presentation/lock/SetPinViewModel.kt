package com.aha.wealth.presentation.lock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
) : ViewModel() {
    private val _uiState = MutableStateFlow(SetPinUiState())
    val uiState: StateFlow<SetPinUiState> = _uiState.asStateFlow()

    private var entry = PinEntry()
    private var first: String? = null
    private var saving = false

    fun onDigit(digit: Int) {
        if (_uiState.value.isDone || saving) return
        entry = entry.add(digit)
        _uiState.update { it.copy(entered = entry.length) }
        if (entry.isComplete) onEntryComplete()
    }

    fun onDelete() {
        if (_uiState.value.isDone || saving) return
        entry = entry.delete()
        _uiState.update { it.copy(entered = entry.length) }
    }

    fun onReset() {
        if (_uiState.value.isDone || saving) return
        startOver()
        _uiState.update { it.copy(step = SetPinStep.ENTER, entered = 0, mismatch = false, errorCount = 0) }
    }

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
            _uiState.update { it.copy(isDone = true) }
        }
    }

    private fun startOver() {
        first = null
        entry = PinEntry()
    }
}

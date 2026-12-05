package com.aha.wealth.presentation.platform.form

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.domain.platform.CreatePlatformUseCase
import com.aha.wealth.domain.platform.PlatformError
import com.aha.wealth.domain.platform.PlatformInput
import com.aha.wealth.domain.platform.PlatformResult
import com.aha.wealth.domain.platform.PlatformType
import com.aha.wealth.domain.platform.PlatformValidation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PlatformFormUiState(
    val name: String = "",
    val type: PlatformType = PlatformType.BANK,
    val note: String = "",
    val nameError: PlatformError? = null,
    val noteError: PlatformError? = null,
    val isSaving: Boolean = false,
    val showDiscardDialog: Boolean = false,
    val savedPlatformId: String? = null,
    val exitRequested: Boolean = false,
) {
    val nameCount: Int get() = PlatformValidation.charCount(name)
    val noteCount: Int get() = PlatformValidation.charCount(note)
    val hasChanges: Boolean get() = name.isNotEmpty() || type != PlatformType.BANK || note.isNotEmpty()
}

@HiltViewModel
class PlatformFormViewModel @Inject constructor(
    private val createPlatform: CreatePlatformUseCase,
) : ViewModel() {
    private val state = MutableStateFlow(PlatformFormUiState())
    val uiState: StateFlow<PlatformFormUiState> = state.asStateFlow()

    fun onNameChange(name: String) = state.update { it.copy(name = name, nameError = null) }

    fun onTypeChange(type: PlatformType) = state.update { it.copy(type = type) }

    fun onNoteChange(note: String) = state.update { it.copy(note = note, noteError = null) }

    fun save() {
        val current = state.value
        if (current.isSaving) return
        state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = createPlatform(PlatformInput(current.name, current.type, current.note))
            state.update {
                when (result) {
                    is PlatformResult.Saved -> {
                        it.copy(isSaving = false, savedPlatformId = result.id)
                    }

                    is PlatformResult.Invalid -> {
                        it.copy(
                            isSaving = false,
                            nameError = result.error.takeUnless { error -> error == PlatformError.NoteTooLong },
                            noteError = result.error.takeIf { error -> error == PlatformError.NoteTooLong },
                        )
                    }
                }
            }
        }
    }

    fun requestExit() =
        state.update { if (it.hasChanges) it.copy(showDiscardDialog = true) else it.copy(exitRequested = true) }

    fun confirmDiscard() = state.update { it.copy(showDiscardDialog = false, exitRequested = true) }

    fun dismissDiscard() = state.update { it.copy(showDiscardDialog = false) }
}

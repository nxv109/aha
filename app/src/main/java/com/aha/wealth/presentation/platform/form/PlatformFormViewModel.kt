package com.aha.wealth.presentation.platform.form

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.navigation.PlatformRoutes
import com.aha.wealth.domain.platform.CreatePlatformUseCase
import com.aha.wealth.domain.platform.PlatformActionResult
import com.aha.wealth.domain.platform.PlatformError
import com.aha.wealth.domain.platform.PlatformInput
import com.aha.wealth.domain.platform.PlatformRepository
import com.aha.wealth.domain.platform.PlatformResult
import com.aha.wealth.domain.platform.PlatformType
import com.aha.wealth.domain.platform.PlatformValidation
import com.aha.wealth.domain.platform.RestorePlatformUseCase
import com.aha.wealth.domain.platform.UpdatePlatformUseCase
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
    val restoredPlatformId: String? = null,
    val exitRequested: Boolean = false,
    val isEditing: Boolean = false,
    val isLoading: Boolean = false,
    val initialName: String = "",
    val initialType: PlatformType = PlatformType.BANK,
    val initialNote: String = "",
) {
    val nameCount: Int get() = PlatformValidation.charCount(name)
    val noteCount: Int get() = PlatformValidation.charCount(note)
    val hasChanges: Boolean get() = name != initialName || type != initialType || note != initialNote
}

@HiltViewModel
class PlatformFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val createPlatform: CreatePlatformUseCase,
    private val updatePlatform: UpdatePlatformUseCase,
    private val restorePlatform: RestorePlatformUseCase,
    private val repository: PlatformRepository,
) : ViewModel() {
    private val editingId: String? = savedStateHandle[PlatformRoutes.ARG_ID]
    private val state =
        MutableStateFlow(PlatformFormUiState(isEditing = editingId != null, isLoading = editingId != null))
    val uiState: StateFlow<PlatformFormUiState> = state.asStateFlow()

    init {
        editingId?.let { id -> viewModelScope.launch { load(id) } }
    }

    private suspend fun load(id: String) {
        val platform = repository.getById(id)
        state.update {
            if (platform == null) {
                it.copy(isLoading = false, exitRequested = true)
            } else {
                val note = platform.note.orEmpty()
                it.copy(
                    isLoading = false,
                    name = platform.name,
                    type = platform.type,
                    note = note,
                    initialName = platform.name,
                    initialType = platform.type,
                    initialNote = note,
                )
            }
        }
    }

    fun onNameChange(name: String) = state.update { it.copy(name = name, nameError = null) }

    fun onTypeChange(type: PlatformType) = state.update { it.copy(type = type) }

    fun onNoteChange(note: String) = state.update { it.copy(note = note, noteError = null) }

    fun save() {
        val current = state.value
        if (current.isSaving || current.isLoading) return
        state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val input = PlatformInput(current.name, current.type, current.note)
            val result = editingId?.let { updatePlatform(it, input) } ?: createPlatform(input)
            state.update { it.afterSave(result) }
        }
    }

    private fun PlatformFormUiState.afterSave(result: PlatformResult): PlatformFormUiState =
        when (result) {
            is PlatformResult.Saved -> {
                copy(isSaving = false, savedPlatformId = result.id)
            }

            PlatformResult.Invalid(PlatformError.NotFound) -> {
                copy(isSaving = false, exitRequested = true)
            }

            is PlatformResult.Invalid -> {
                copy(
                    isSaving = false,
                    nameError = result.error.takeUnless { it == PlatformError.NoteTooLong },
                    noteError = result.error.takeIf { it == PlatformError.NoteTooLong },
                )
            }
        }

    fun restoreArchived() {
        val archived = state.value.nameError as? PlatformError.NameTakenByArchived ?: return
        viewModelScope.launch {
            when (restorePlatform(archived.id)) {
                PlatformActionResult.Done -> {
                    state.update { it.copy(restoredPlatformId = archived.id) }
                }

                else -> {
                    state.update { it.copy(nameError = null) }
                }
            }
        }
    }

    fun requestExit() =
        state.update { if (it.hasChanges) it.copy(showDiscardDialog = true) else it.copy(exitRequested = true) }

    fun confirmDiscard() = state.update { it.copy(showDiscardDialog = false, exitRequested = true) }

    fun dismissDiscard() = state.update { it.copy(showDiscardDialog = false) }
}

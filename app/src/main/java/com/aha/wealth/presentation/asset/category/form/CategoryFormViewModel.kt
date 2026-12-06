package com.aha.wealth.presentation.asset.category.form

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.common.NameNormalizer
import com.aha.wealth.core.navigation.CategoryRoutes
import com.aha.wealth.domain.asset.AssetCategoryRepository
import com.aha.wealth.domain.asset.CategoryError
import com.aha.wealth.domain.asset.CategoryInput
import com.aha.wealth.domain.asset.CategoryResult
import com.aha.wealth.domain.asset.CategoryValidation
import com.aha.wealth.domain.asset.CreateCategoryUseCase
import com.aha.wealth.domain.asset.UpdateCategoryUseCase
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.platform.PlatformValidation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CategoryFormUiState(
    val name: String = "",
    val method: ValuationMethod = ValuationMethod.TOTAL_VALUE,
    val initialName: String = "",
    val initialMethod: ValuationMethod = ValuationMethod.TOTAL_VALUE,
    val nameError: CategoryError? = null,
    /** After the first save attempt, errors follow the typing (S9). */
    val attempted: Boolean = false,
    val isEditing: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val showDiscardDialog: Boolean = false,
    val savedCategoryId: String? = null,
    val exitRequested: Boolean = false,
) {
    val nameCount: Int get() = PlatformValidation.charCount(name)
    val hasChanges: Boolean get() = name != initialName || method != initialMethod
}

/** S9: adds a custom group (F-004 G1–G3) or edits one (G4). */
@HiltViewModel
class CategoryFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val createCategory: CreateCategoryUseCase,
    private val updateCategory: UpdateCategoryUseCase,
    private val repository: AssetCategoryRepository,
) : ViewModel() {
    private val editingId: String? = savedStateHandle[CategoryRoutes.ARG_ID]
    private val state =
        MutableStateFlow(CategoryFormUiState(isEditing = editingId != null, isLoading = editingId != null))
    val uiState: StateFlow<CategoryFormUiState> = state.asStateFlow()

    init {
        editingId?.let { id -> viewModelScope.launch { load(id) } }
    }

    /** Only a custom group opens for editing (G4); anything else leaves the form. */
    private suspend fun load(id: String) {
        val category = repository.get(id)?.takeUnless { it.isDefault }
        state.update {
            if (category == null) {
                it.copy(isLoading = false, exitRequested = true)
            } else {
                val name = category.name.orEmpty()
                it.copy(
                    isLoading = false,
                    name = name,
                    method = category.defaultMethod,
                    initialName = name,
                    initialMethod = category.defaultMethod,
                )
            }
        }
    }

    /** After the first attempt the length rules follow the typing; a name clash waits for the next save. */
    fun onNameChange(name: String) =
        state.update {
            it.copy(
                name = name,
                nameError = if (it.attempted) CategoryValidation.nameError(NameNormalizer.displayName(name)) else null,
            )
        }

    fun onMethodChange(method: ValuationMethod) = state.update { it.copy(method = method) }

    fun save() {
        val current = state.value
        if (current.isSaving || current.isLoading) return
        state.update { it.copy(isSaving = true, attempted = true) }
        viewModelScope.launch {
            val input = CategoryInput(current.name, current.method)
            val result = editingId?.let { updateCategory(it, input) } ?: createCategory(input)
            state.update {
                when (result) {
                    is CategoryResult.Saved -> it.copy(isSaving = false, savedCategoryId = result.id)
                    is CategoryResult.Invalid -> it.afterError(result.error)
                }
            }
        }
    }

    private fun CategoryFormUiState.afterError(error: CategoryError) =
        when (error) {
            CategoryError.NotFound, CategoryError.NotEditable -> copy(isSaving = false, exitRequested = true)
            else -> copy(isSaving = false, nameError = error)
        }

    fun requestExit() =
        state.update { if (it.hasChanges) it.copy(showDiscardDialog = true) else it.copy(exitRequested = true) }

    fun confirmDiscard() = state.update { it.copy(showDiscardDialog = false, exitRequested = true) }

    fun dismissDiscard() = state.update { it.copy(showDiscardDialog = false) }
}

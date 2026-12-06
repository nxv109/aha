package com.aha.wealth.presentation.asset.category.form

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.common.NameNormalizer
import com.aha.wealth.domain.asset.CategoryError
import com.aha.wealth.domain.asset.CategoryInput
import com.aha.wealth.domain.asset.CategoryResult
import com.aha.wealth.domain.asset.CategoryValidation
import com.aha.wealth.domain.asset.CreateCategoryUseCase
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

/** S9: adds a custom group (F-004 G1–G3). */
@HiltViewModel
class CategoryFormViewModel @Inject constructor(
    private val createCategory: CreateCategoryUseCase,
) : ViewModel() {
    private val state = MutableStateFlow(CategoryFormUiState())
    val uiState: StateFlow<CategoryFormUiState> = state.asStateFlow()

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
            val result = createCategory(CategoryInput(current.name, current.method))
            state.update {
                when (result) {
                    is CategoryResult.Saved -> it.copy(isSaving = false, savedCategoryId = result.id)
                    is CategoryResult.Invalid -> it.copy(isSaving = false, nameError = result.error)
                }
            }
        }
    }

    fun requestExit() =
        state.update { if (it.hasChanges) it.copy(showDiscardDialog = true) else it.copy(exitRequested = true) }

    fun confirmDiscard() = state.update { it.copy(showDiscardDialog = false, exitRequested = true) }

    fun dismissDiscard() = state.update { it.copy(showDiscardDialog = false) }
}

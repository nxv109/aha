package com.aha.wealth.presentation.asset.form

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.domain.asset.AssetError
import com.aha.wealth.domain.asset.AssetResult
import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.presentation.asset.detail.amountDigits
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the add and edit forms share: the draft, errors that follow each edit after the first save, leaving. */
abstract class AssetDraftViewModel : ViewModel() {
    protected val state = MutableStateFlow(AssetFormUiState())
    val uiState: StateFlow<AssetFormUiState> = state.asStateFlow()

    /** The checks that need no lookup, run again on each edit once the user has pressed "Lưu". */
    protected abstract fun validate(
        current: AssetFormUiState,
        draft: AssetDraft,
    ): Set<AssetError>

    protected abstract suspend fun submit(draft: AssetDraft): AssetResult

    fun onNameChange(name: String) = edit(clears = setOf(AssetError.NameTaken)) { copy(name = name) }

    fun onPlatformChange(platformId: String) = edit(clears = SERVER_ERRORS) { copy(platformId = platformId) }

    /** A platform made through "+ Nền tảng mới" is picked; it joins [AssetFormUiState.platforms] from the DB. */
    fun onPlatformCreated(platformId: String) = onPlatformChange(platformId)

    fun onUnitChange(unit: AssetUnit) {
        if (unit in state.value.units) edit { copy(unit = unit) }
    }

    fun onCostBasisChange(text: String) = edit { copy(costBasis = text.amountDigits()) }

    fun onNoteChange(note: String) = edit { copy(note = note) }

    fun toggleMore() = state.update { it.copy(moreExpanded = !it.moreExpanded) }

    fun save() {
        val current = state.value
        if (current.isSaving || current.isLoading) return
        state.update { it.copy(isSaving = true, submitted = true) }
        viewModelScope.launch {
            val result = submit(current.draft)
            state.update {
                when (result) {
                    is AssetResult.Saved -> {
                        it.copy(isSaving = false, savedAssetId = result.id)
                    }

                    // The add flow saves from its review; what is wrong is fixed on the details step.
                    is AssetResult.Invalid -> {
                        it.copy(
                            isSaving = false,
                            errors = result.errors,
                            step = AddAssetStep.DETAILS,
                        )
                    }

                    AssetResult.Missing -> {
                        it.copy(isSaving = false, exitRequested = true)
                    }
                }
            }
        }
    }

    fun requestExit() =
        state.update { if (it.hasChanges) it.copy(showDiscardDialog = true) else it.copy(exitRequested = true) }

    fun confirmDiscard() = state.update { it.copy(showDiscardDialog = false, exitRequested = true) }

    fun dismissDiscard() = state.update { it.copy(showDiscardDialog = false) }

    protected fun edit(
        clears: Set<AssetError> = emptySet(),
        change: AssetFormUiState.() -> AssetFormUiState = { this },
        draftChange: AssetDraft.() -> AssetDraft,
    ) = state.update { before ->
        val current = before.change()
        val draft = current.draft.draftChange()
        val errors =
            if (current.submitted) {
                validate(current, draft) + (current.errors intersect SERVER_ERRORS - clears)
            } else {
                current.errors
            }
        current.copy(draft = draft, errors = errors)
    }

    private companion object {
        val SERVER_ERRORS = setOf(AssetError.NameTaken, AssetError.PlatformUnavailable)
    }
}

package com.aha.wealth.presentation.asset.form

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.navigation.AssetRoutes
import com.aha.wealth.domain.asset.AssetError
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.asset.AssetResult
import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.asset.AssetValidation
import com.aha.wealth.domain.asset.CreateAssetUseCase
import com.aha.wealth.domain.asset.DefaultAssetCategories
import com.aha.wealth.domain.asset.NewAssetInput
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.platform.Platform
import com.aha.wealth.domain.platform.PlatformRepository
import com.aha.wealth.domain.platform.PlatformStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

data class AssetDraft(
    val name: String = "",
    val platformId: String? = null,
    val valuationMethod: ValuationMethod = ValuationMethod.TOTAL_VALUE,
    val unit: AssetUnit? = null,
    val quantity: String = "",
    val unitPrice: String = "",
    val totalValue: String = "",
    val valuationDate: LocalDate = LocalDate.MIN,
    val costBasis: String = "",
    val note: String = "",
) {
    fun toInput(categoryId: String) =
        NewAssetInput(
            name = name,
            categoryId = categoryId,
            platformId = platformId,
            valuationMethod = valuationMethod,
            unit = unit,
            quantity = quantity,
            unitPrice = unitPrice,
            totalValue = totalValue,
            valuationDate = valuationDate,
            costBasis = costBasis,
            note = note,
        )
}

data class AssetFormUiState(
    val categoryId: String = "",
    val today: LocalDate = LocalDate.MIN,
    val draft: AssetDraft = AssetDraft(),
    val initialDraft: AssetDraft = AssetDraft(),
    val platforms: List<Platform> = emptyList(),
    val moreExpanded: Boolean = false,
    val errors: Set<AssetError> = emptySet(),
    val submitted: Boolean = false,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val showDiscardDialog: Boolean = false,
    val savedAssetId: String? = null,
    val exitRequested: Boolean = false,
) {
    val hasChanges: Boolean get() = draft != initialDraft
}

@HiltViewModel
class AssetFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val createAsset: CreateAssetUseCase,
    private val assets: AssetRepository,
    private val platforms: PlatformRepository,
    clock: Clock,
    zoneId: ZoneId,
) : ViewModel() {
    private val categoryId: String = checkNotNull(savedStateHandle[AssetRoutes.ARG_CATEGORY])
    private val state = MutableStateFlow(AssetFormUiState())
    val uiState: StateFlow<AssetFormUiState> = state.asStateFlow()

    init {
        val category = DefaultAssetCategories.byId(categoryId)
        if (category == null) {
            state.value = AssetFormUiState(isLoading = false, exitRequested = true)
        } else {
            val today = Instant.ofEpochMilli(clock.nowMillis()).atZone(zoneId).toLocalDate()
            val draft =
                AssetDraft(
                    valuationMethod = category.defaultMethod,
                    unit = category.units.firstOrNull(),
                    valuationDate = today,
                )
            state.value = AssetFormUiState(categoryId = categoryId, today = today, draft = draft, initialDraft = draft)
            viewModelScope.launch { followPlatforms() }
        }
    }

    private suspend fun followPlatforms() {
        val latestPlatformId =
            assets
                .observeAll()
                .first()
                .map { it.asset }
                .filter { it.categoryId == categoryId }
                .maxByOrNull { it.createdAt }
                ?.platformId
        platforms.observeAll().collect { all ->
            val active = all.filter { it.status == PlatformStatus.ACTIVE }
            state.update { current ->
                if (!current.isLoading) {
                    current.copy(platforms = active)
                } else {
                    val draft =
                        current.draft.copy(
                            platformId =
                                latestPlatformId?.takeIf { id ->
                                    active.any {
                                        it.id ==
                                            id
                                    }
                                },
                        )
                    current.copy(platforms = active, draft = draft, initialDraft = draft, isLoading = false)
                }
            }
        }
    }

    fun onNameChange(name: String) = edit(clears = setOf(AssetError.NameTaken)) { copy(name = name) }

    fun onPlatformChange(platformId: String) = edit(clears = SERVER_ERRORS) { copy(platformId = platformId) }

    fun onTotalValueChange(text: String) = edit { copy(totalValue = text.digits()) }

    fun onDateChange(date: LocalDate) = edit { copy(valuationDate = date) }

    fun onCostBasisChange(text: String) = edit { copy(costBasis = text.digits()) }

    fun onNoteChange(note: String) = edit { copy(note = note) }

    fun toggleMore() = state.update { it.copy(moreExpanded = !it.moreExpanded) }

    fun save() {
        val current = state.value
        if (current.isSaving || current.isLoading) return
        state.update { it.copy(isSaving = true, submitted = true) }
        viewModelScope.launch {
            val result = createAsset(current.draft.toInput(categoryId))
            state.update {
                when (result) {
                    is AssetResult.Saved -> it.copy(isSaving = false, savedAssetId = result.id)
                    is AssetResult.Invalid -> it.copy(isSaving = false, errors = result.errors)
                }
            }
        }
    }

    fun requestExit() =
        state.update { if (it.hasChanges) it.copy(showDiscardDialog = true) else it.copy(exitRequested = true) }

    fun confirmDiscard() = state.update { it.copy(showDiscardDialog = false, exitRequested = true) }

    fun dismissDiscard() = state.update { it.copy(showDiscardDialog = false) }

    private fun edit(
        clears: Set<AssetError> = emptySet(),
        change: AssetDraft.() -> AssetDraft,
    ) = state.update { current ->
        val draft = current.draft.change()
        val errors =
            if (current.submitted) {
                AssetValidation.validate(draft.toInput(categoryId), current.today) +
                    (current.errors intersect SERVER_ERRORS - clears)
            } else {
                current.errors
            }
        current.copy(draft = draft, errors = errors)
    }

    private fun String.digits() = filter(Char::isDigit)

    private companion object {
        val SERVER_ERRORS = setOf(AssetError.NameTaken, AssetError.PlatformUnavailable)
    }
}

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
import com.aha.wealth.domain.asset.ValuationMethod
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
            state.value =
                AssetFormUiState(
                    categoryId = categoryId,
                    today = today,
                    draft = draft,
                    initialDraft = draft,
                    units = category.units,
                    canChangeMethod = ValuationMethod.entries.all(category::allows),
                )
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

    /** A platform made through "+ Nền tảng mới" is picked; it joins [AssetFormUiState.platforms] from the DB. */
    fun onPlatformCreated(platformId: String) = onPlatformChange(platformId)

    fun onMethodChange(method: ValuationMethod) {
        if (state.value.canChangeMethod) edit { copy(valuationMethod = method) }
    }

    fun onUnitChange(unit: AssetUnit) {
        if (unit in state.value.units) edit { copy(unit = unit) }
    }

    fun onQuantityChange(text: String) = edit { copy(quantity = text.decimal()) }

    fun onUnitPriceChange(text: String) = edit { copy(unitPrice = text.digits()) }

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

    /** Digits with at most one decimal comma; a dot from the keypad's decimal key counts as the comma. */
    private fun String.decimal(): String {
        val kept = replace('.', ',').filter { it.isDigit() || it == ',' }
        val comma = kept.indexOf(',')
        return if (comma < 0) kept else kept.substring(0, comma + 1) + kept.substring(comma + 1).replace(",", "")
    }

    private companion object {
        val SERVER_ERRORS = setOf(AssetError.NameTaken, AssetError.PlatformUnavailable)
    }
}

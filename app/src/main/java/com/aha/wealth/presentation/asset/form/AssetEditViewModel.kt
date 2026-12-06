package com.aha.wealth.presentation.asset.form

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.navigation.AssetRoutes
import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.AssetCategory
import com.aha.wealth.domain.asset.AssetCategoryRepository
import com.aha.wealth.domain.asset.AssetEditRules
import com.aha.wealth.domain.asset.AssetError
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.asset.AssetResult
import com.aha.wealth.domain.asset.UpdateAssetUseCase
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.platform.PlatformRepository
import com.aha.wealth.domain.platform.PlatformStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The asset form in edit mode (A4): name, group, platform, cost basis, note, and the unit while it may change. */
@HiltViewModel
class AssetEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val updateAsset: UpdateAssetUseCase,
    private val assets: AssetRepository,
    private val platforms: PlatformRepository,
    private val categoryRepository: AssetCategoryRepository,
) : AssetDraftViewModel() {
    private val assetId: String = checkNotNull(savedStateHandle[AssetRoutes.ARG_ID])
    private var asset: Asset? = null
    private var valuationCount = 0
    private var allCategories: List<AssetCategory> = emptyList()

    init {
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        val stored = assets.get(assetId)
        if (stored == null) {
            state.value = AssetFormUiState(isLoading = false, exitRequested = true)
            return
        }
        asset = stored
        valuationCount = assets.valuationCount(assetId)
        allCategories = categoryRepository.observeAll().first()
        val draft =
            AssetDraft(
                name = stored.name,
                platformId = stored.platformId,
                valuationMethod = stored.valuationMethod,
                unit = stored.unit,
                costBasis = stored.costBasis?.toPlainString().orEmpty(),
                note = stored.note.orEmpty(),
                categoryId = stored.categoryId,
            )
        state.value =
            AssetFormUiState(
                category = categoryOf(stored.categoryId) ?: AssetCategory.unknown(stored.categoryId),
                draft = draft,
                initialDraft = draft,
                moreExpanded = true,
                units = unitsOf(stored.categoryId),
                isEdit = true,
                categories = AssetEditRules.categoriesFor(stored, valuationCount, allCategories),
            )
        platforms.observeAll().collect { all ->
            val offered = all.filter { it.status == PlatformStatus.ACTIVE || it.id == stored.platformId }
            state.update { it.copy(platforms = offered, isLoading = false) }
        }
    }

    fun onCategoryChange(categoryId: String) {
        val category = state.value.categories.firstOrNull { it.id == categoryId } ?: return
        val units = unitsOf(categoryId)
        edit(change = { copy(category = category, units = units) }) {
            val byQuantity = valuationMethod == ValuationMethod.QUANTITY_PRICE
            val categoryUnits = categoryOf(categoryId)?.units.orEmpty()
            copy(
                categoryId = categoryId,
                unit = if (!byQuantity || unit in categoryUnits) unit else categoryUnits.firstOrNull(),
            )
        }
    }

    /** The units the form offers: those of the group while A4 lets the unit change, otherwise none. */
    private fun unitsOf(categoryId: String) =
        if (AssetEditRules.canChangeUnit(checkNotNull(asset), valuationCount)) {
            categoryOf(categoryId)?.units.orEmpty()
        } else {
            emptyList()
        }

    private fun categoryOf(categoryId: String) = allCategories.firstOrNull { it.id == categoryId }

    override fun validate(
        current: AssetFormUiState,
        draft: AssetDraft,
    ): Set<AssetError> =
        AssetEditRules.validate(draft.toEdit(), checkNotNull(asset), valuationCount, categoryOf(draft.categoryId))

    override suspend fun submit(draft: AssetDraft): AssetResult = updateAsset(assetId, draft.toEdit())
}

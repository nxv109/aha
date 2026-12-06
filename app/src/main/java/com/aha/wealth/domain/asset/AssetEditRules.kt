package com.aha.wealth.domain.asset

import com.aha.wealth.domain.platform.PlatformValidation

/** What the edit form may change (A4): never the quantity, price, value or valuation date. */
data class AssetEdit(
    val name: String,
    val categoryId: String,
    val platformId: String?,
    val unit: AssetUnit?,
    val costBasis: String,
    val note: String,
)

object AssetEditRules {
    /** A4: the unit changes only on a quantity asset that still has exactly one valuation. */
    fun canChangeUnit(
        asset: Asset,
        valuationCount: Int,
    ): Boolean = asset.valuationMethod == ValuationMethod.QUANTITY_PRICE && valuationCount == 1

    /** The groups of [categories] an asset may move to: same method, and its own unit when the unit is locked. */
    fun categoriesFor(
        asset: Asset,
        valuationCount: Int,
        categories: List<AssetCategory>,
    ): List<AssetCategory> {
        val unitFree = asset.valuationMethod == ValuationMethod.TOTAL_VALUE || canChangeUnit(asset, valuationCount)
        return categories.filter {
            val offered = it.status == AssetCategoryStatus.ACTIVE || it.id == asset.categoryId
            offered && it.allows(asset.valuationMethod) && (unitFree || asset.unit in it.units)
        }
    }

    /**
     * The checks that need no lookup; the platform and duplicate name are checked by [UpdateAssetUseCase].
     * [category] is the group [AssetEdit.categoryId] names, or null when there is no such group.
     */
    fun validate(
        edit: AssetEdit,
        asset: Asset,
        valuationCount: Int,
        category: AssetCategory?,
    ): Set<AssetError> =
        buildSet {
            AssetValidation.nameError(edit.name)?.let(::add)
            if (PlatformValidation.charCount(edit.note.trim()) > AssetValidation.NOTE_MAX_LENGTH) {
                add(AssetError.NoteTooLong)
            }
            if (edit.platformId == null) add(AssetError.PlatformMissing)
            if (edit.costBasis.isNotBlank() && DecimalInput.parse(edit.costBasis)?.isWhole() != true) {
                add(AssetError.CostBasisInvalid)
            }
            categoryError(edit, asset, valuationCount, category)?.let(::add)
        }

    private fun categoryError(
        edit: AssetEdit,
        asset: Asset,
        valuationCount: Int,
        category: AssetCategory?,
    ): AssetError? {
        if (category == null) return AssetError.CategoryUnknown
        val byQuantity = asset.valuationMethod == ValuationMethod.QUANTITY_PRICE
        return when {
            category.status == AssetCategoryStatus.ARCHIVED && category.id != asset.categoryId -> {
                AssetError.CategoryUnavailable
            }

            !category.allows(asset.valuationMethod) -> {
                AssetError.MethodNotAllowed
            }

            !byQuantity -> {
                null
            }

            edit.unit !in category.units -> {
                AssetError.UnitInvalid
            }

            edit.unit != asset.unit && !canChangeUnit(asset, valuationCount) -> {
                AssetError.UnitLocked
            }

            else -> {
                null
            }
        }
    }
}

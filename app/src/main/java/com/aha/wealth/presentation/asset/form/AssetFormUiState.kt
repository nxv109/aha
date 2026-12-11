package com.aha.wealth.presentation.asset.form

import com.aha.wealth.domain.asset.AssetCategory
import com.aha.wealth.domain.asset.AssetEdit
import com.aha.wealth.domain.asset.AssetError
import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.asset.DecimalInput
import com.aha.wealth.domain.asset.NewAssetInput
import com.aha.wealth.domain.asset.ValuationMath
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.platform.Platform
import java.math.BigDecimal
import java.time.LocalDate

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
    val categoryId: String = "",
) {
    fun toEdit() = AssetEdit(name, categoryId, platformId, unit, costBasis, note)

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
    /** The asset's group; null only while loading. */
    val category: AssetCategory? = null,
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
    val units: List<AssetUnit> = emptyList(),
    val canChangeMethod: Boolean = false,
    val isEdit: Boolean = false,
    /** The groups the edit form offers (A4); empty when adding. */
    val categories: List<AssetCategory> = emptyList(),
    /** The add flow's step; the edit form stays on [AddAssetStep.DETAILS]. */
    val step: AddAssetStep = AddAssetStep.DETAILS,
    /** The total of S0 when the review opened, before this asset is added (S6c). */
    val totalBefore: BigDecimal? = null,
    /** G-S7: the active goals offered and the shares picked for the new asset. */
    val goals: GoalStep = GoalStep(),
) {
    val categoryId: String get() = category?.id.orEmpty()

    val hasChanges: Boolean get() = draft != initialDraft

    /** Quantity × price worked out while typing, or null until both are positive numbers. */
    val currentValue: BigDecimal?
        get() {
            val quantity = DecimalInput.parse(draft.quantity)?.takeIf { it.signum() > 0 } ?: return null
            val unitPrice = DecimalInput.parse(draft.unitPrice)?.takeIf { it.signum() > 0 } ?: return null
            return ValuationMath.value(quantity, unitPrice)
        }

    /** The value the new asset adds to the total: the worked-out or typed value, or null while incomplete. */
    val addedValue: BigDecimal?
        get() =
            if (draft.valuationMethod == ValuationMethod.QUANTITY_PRICE) {
                currentValue
            } else {
                DecimalInput.parse(draft.totalValue)?.takeIf { it.signum() > 0 }
            }

    /** Whether the add form shows the cost basis field up front: only for invested groups (cash has none). */
    val asksForCostBasis: Boolean
        get() = !isEdit && category?.countsAsInvestment == true

    /** What "Dùng … làm giá vốn" puts in the cost basis field, or null while the add form offers nothing. */
    val costBasisOffer: BigDecimal?
        get() {
            if (!asksForCostBasis) return null
            val value = addedValue ?: return null
            return value.takeUnless { DecimalInput.parse(draft.costBasis)?.compareTo(it) == 0 }
        }
}

class AssetFormActions(
    val onNameChange: (String) -> Unit,
    val onCategoryChange: (String) -> Unit,
    val onPlatformChange: (String) -> Unit,
    val onAddPlatform: () -> Unit,
    val onMethodChange: (ValuationMethod) -> Unit,
    val onUnitChange: (AssetUnit) -> Unit,
    val onQuantityChange: (String) -> Unit,
    val onUnitPriceChange: (String) -> Unit,
    val onTotalValueChange: (String) -> Unit,
    val onDateChange: (LocalDate) -> Unit,
    val onCostBasisChange: (String) -> Unit,
    val onNoteChange: (String) -> Unit,
    val onToggleMore: () -> Unit,
    val onSave: () -> Unit,
    val onBack: () -> Unit,
    val onConfirmDiscard: () -> Unit,
    val onDismissDiscard: () -> Unit,
    val onUseValueAsCostBasis: () -> Unit = {},
)

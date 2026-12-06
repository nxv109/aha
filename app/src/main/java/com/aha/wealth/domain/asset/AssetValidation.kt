package com.aha.wealth.domain.asset

import com.aha.wealth.core.common.NameNormalizer
import com.aha.wealth.domain.platform.PlatformValidation
import java.time.LocalDate

object AssetValidation {
    const val NAME_MAX_LENGTH = 50
    const val NOTE_MAX_LENGTH = 500
    const val QUANTITY_MAX_DECIMALS = 6

    /** [category] is the group [NewAssetInput.categoryId] names, or null when there is no such group. */
    fun validate(
        input: NewAssetInput,
        category: AssetCategory?,
        today: LocalDate,
    ): Set<AssetError> =
        buildSet {
            nameError(input.name)?.let(::add)
            if (PlatformValidation.charCount(input.note.trim()) > NOTE_MAX_LENGTH) add(AssetError.NoteTooLong)
            if (input.platformId == null) add(AssetError.PlatformMissing)
            methodError(input, category)?.let(::add)
            when (input.valuationMethod) {
                ValuationMethod.TOTAL_VALUE -> {
                    if (!isPositiveWhole(input.totalValue)) add(AssetError.AmountInvalid)
                }

                ValuationMethod.QUANTITY_PRICE -> {
                    quantityError(input.quantity)?.let(::add)
                    if (!isPositiveWhole(input.unitPrice)) add(AssetError.PriceInvalid)
                }
            }
            if (input.costBasis.isNotBlank() && DecimalInput.parse(input.costBasis)?.isWhole() != true) {
                add(AssetError.CostBasisInvalid)
            }
            if (input.valuationDate.isAfter(today)) add(AssetError.DateInFuture)
        }

    fun nameError(rawName: String): AssetError? {
        val length = PlatformValidation.charCount(NameNormalizer.displayName(rawName))
        return when {
            length == 0 -> AssetError.NameEmpty
            length > NAME_MAX_LENGTH -> AssetError.NameTooLong
            else -> null
        }
    }

    private fun methodError(
        input: NewAssetInput,
        category: AssetCategory?,
    ): AssetError? {
        if (category == null) return AssetError.CategoryUnknown
        val needsUnit = input.valuationMethod == ValuationMethod.QUANTITY_PRICE
        return when {
            category.status == AssetCategoryStatus.ARCHIVED -> AssetError.CategoryUnavailable
            !category.allows(input.valuationMethod) -> AssetError.MethodNotAllowed
            needsUnit && input.unit !in category.units -> AssetError.UnitInvalid
            else -> null
        }
    }

    internal fun quantityError(text: String): AssetError? {
        val quantity = DecimalInput.parse(text)
        return when {
            quantity == null || quantity.signum() <= 0 -> AssetError.QuantityInvalid
            quantity.stripTrailingZeros().scale() > QUANTITY_MAX_DECIMALS -> AssetError.QuantityTooPrecise
            else -> null
        }
    }

    internal fun isPositiveWhole(text: String): Boolean =
        DecimalInput.parse(text)?.let { it.signum() > 0 && it.isWhole() } == true
}

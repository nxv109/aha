package com.aha.wealth.domain.csvimport

import com.aha.wealth.domain.asset.DecimalInput
import com.aha.wealth.domain.asset.NewAssetInput
import com.aha.wealth.domain.asset.ValuationMath
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.normalized
import java.math.BigDecimal

/** The amounts of a checked row, read the way the asset form reads them. Only for rows whose amount cells are right. */
object ImportAmounts {
    fun quantity(input: NewAssetInput): BigDecimal? = input.quantity.takeIf { isQuantityPrice(input) }?.let(::amount)

    fun unitPrice(input: NewAssetInput): BigDecimal? = input.unitPrice.takeIf { isQuantityPrice(input) }?.let(::amount)

    fun value(input: NewAssetInput): BigDecimal =
        if (isQuantityPrice(input)) {
            ValuationMath.value(amount(input.quantity), amount(input.unitPrice))
        } else {
            amount(input.totalValue)
        }

    fun costBasis(input: NewAssetInput): BigDecimal? = input.costBasis.takeIf { it.isNotBlank() }?.let(::amount)

    private fun isQuantityPrice(input: NewAssetInput) = input.valuationMethod == ValuationMethod.QUANTITY_PRICE

    private fun amount(text: String): BigDecimal = checkNotNull(DecimalInput.parse(text)).normalized()
}

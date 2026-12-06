package com.aha.wealth.domain.asset

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

/** What the owner typed for one valuation; only the fields of the asset's method are read. */
data class ValuationInput(
    val quantity: String = "",
    val unitPrice: String = "",
    val amount: String = "",
    val date: LocalDate,
)

object ValuationRules {
    private val bigJumpLimit = BigDecimal("0.20")

    /** V1: the numbers of the asset's method and a date that is not after today. */
    fun validate(
        method: ValuationMethod,
        input: ValuationInput,
        today: LocalDate,
    ): Set<AssetError> =
        buildSet {
            when (method) {
                ValuationMethod.QUANTITY_PRICE -> {
                    AssetValidation.quantityError(input.quantity)?.let(::add)
                    if (!AssetValidation.isPositiveWhole(input.unitPrice)) add(AssetError.PriceInvalid)
                }

                ValuationMethod.TOTAL_VALUE -> {
                    if (wholeAmount(input.amount) == null) add(AssetError.ValuationAmountInvalid)
                }
            }
            if (input.date.isAfter(today)) add(AssetError.DateInFuture)
        }

    /** The value the typed numbers give, or null while they are not valid. */
    fun value(
        method: ValuationMethod,
        input: ValuationInput,
    ): BigDecimal? =
        when (method) {
            ValuationMethod.TOTAL_VALUE -> {
                wholeAmount(input.amount)
            }

            ValuationMethod.QUANTITY_PRICE -> {
                val valid =
                    AssetValidation.quantityError(input.quantity) == null &&
                        AssetValidation.isPositiveWhole(input.unitPrice)
                if (valid) ValuationMath.value(quantity(input), unitPrice(input)) else null
            }
        }

    /** V5: a signed whole percent when [newValue] moves more than 20% from [compared], else null. */
    fun bigJump(
        newValue: BigDecimal,
        compared: BigDecimal,
    ): Int? {
        if (compared.signum() == 0) return null
        val change = newValue.divide(compared, 4, RoundingMode.HALF_UP) - BigDecimal.ONE
        if (change.abs() <= bigJumpLimit) return null
        return change.movePointRight(2).setScale(0, RoundingMode.HALF_UP).toInt()
    }

    fun change(
        newValue: BigDecimal,
        compared: BigDecimal,
    ): BigDecimal = newValue - compared

    internal fun quantity(input: ValuationInput): BigDecimal =
        checkNotNull(DecimalInput.parse(input.quantity)).normalized()

    internal fun unitPrice(input: ValuationInput): BigDecimal =
        checkNotNull(DecimalInput.parse(input.unitPrice)).normalized()

    private fun wholeAmount(text: String): BigDecimal? = DecimalInput.parse(text)?.takeIf { it.isWhole() }?.normalized()
}

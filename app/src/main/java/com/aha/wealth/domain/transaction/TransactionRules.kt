package com.aha.wealth.domain.transaction

import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.AssetValidation
import com.aha.wealth.domain.asset.DecimalInput
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.isWhole
import com.aha.wealth.domain.platform.PlatformValidation
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

/** T2 and T4: which types an asset takes, what a typed transaction must hold, and what it amounts to. */
object TransactionRules {
    const val NOTE_MAX_LENGTH = 500

    private val everyAsset =
        listOf(TransactionType.INTEREST, TransactionType.DIVIDEND, TransactionType.FEE, TransactionType.OTHER)

    /** T2, in chip order. */
    fun allowedTypes(
        asset: Asset,
        countsAsInvestment: Boolean,
    ): List<TransactionType> =
        when (asset.valuationMethod) {
            ValuationMethod.QUANTITY_PRICE -> {
                listOf(TransactionType.BUY, TransactionType.SELL)
            }

            ValuationMethod.TOTAL_VALUE -> {
                val cashMoves =
                    if (countsAsInvestment) listOf(TransactionType.DEPOSIT, TransactionType.WITHDRAW) else emptyList()
                cashMoves + TransactionType.TRANSFER
            }
        } + everyAsset

    /** T4, without what needs the stored assets (type allowed, tracked, the selling warning). */
    fun validate(
        input: TransactionInput,
        today: LocalDate,
    ): Set<TransactionError> =
        buildSet {
            when (input.type) {
                null -> add(TransactionError.TypeMissing)
                TransactionType.BUY, TransactionType.SELL -> addAll(tradeErrors(input))
                else -> if (positiveWhole(input.amount) == null) add(TransactionError.AmountInvalid)
            }
            if (input.type == TransactionType.TRANSFER && input.counterAssetId == null) {
                add(TransactionError.CounterAssetMissing)
            }
            if (input.date.isAfter(today)) add(TransactionError.DateInFuture)
            if (PlatformValidation.charCount(input.note.trim()) > NOTE_MAX_LENGTH) add(TransactionError.NoteTooLong)
        }

    /** BUY: q × p + fee; SELL: q × p − fee; any other type: the typed amount. Null while the numbers are not valid. */
    fun amount(input: TransactionInput): BigDecimal? =
        when (input.type) {
            null -> {
                null
            }

            TransactionType.BUY, TransactionType.SELL -> {
                if (tradeErrors(input).isNotEmpty()) return null
                val gross = DecimalInput.parse(input.quantity)!! * DecimalInput.parse(input.unitPrice)!!
                val fee = fee(input)!!
                (if (input.type == TransactionType.BUY) gross + fee else gross - fee).wholeDong()
            }

            else -> {
                positiveWhole(input.amount)
            }
        }

    /** T4: a sale of more than the current valuation holds is allowed, only flagged (D-1). */
    fun sellsMoreThanHeld(
        input: TransactionInput,
        heldQuantity: BigDecimal?,
    ): Boolean {
        if (input.type != TransactionType.SELL || heldQuantity == null) return false
        val quantity = DecimalInput.parse(input.quantity) ?: return false
        return quantity > heldQuantity
    }

    /** The typed fee, blank meaning 0; null when it is not a whole number. */
    internal fun fee(input: TransactionInput): BigDecimal? {
        if (input.fee.isBlank()) return BigDecimal.ZERO
        return DecimalInput.parse(input.fee)?.takeIf { it.isWhole() }
    }

    private fun tradeErrors(input: TransactionInput): Set<TransactionError> =
        buildSet {
            val quantity = DecimalInput.parse(input.quantity)
            when {
                quantity == null || quantity.signum() <= 0 -> {
                    add(TransactionError.QuantityInvalid)
                }

                quantity.stripTrailingZeros().scale() > AssetValidation.QUANTITY_MAX_DECIMALS -> {
                    add(
                        TransactionError.QuantityTooPrecise,
                    )
                }
            }
            val price = positiveWhole(input.unitPrice)
            if (price == null) add(TransactionError.PriceInvalid)
            val fee = fee(input)
            if (fee == null) add(TransactionError.FeeInvalid)
            if (isEmpty() && input.type == TransactionType.SELL && quantity!! * price!! < fee!!) {
                add(TransactionError.FeeOverProceeds)
            }
        }

    private fun positiveWhole(text: String): BigDecimal? =
        DecimalInput.parse(text)?.takeIf { it.signum() > 0 && it.isWhole() }?.wholeDong()

    private fun BigDecimal.wholeDong(): BigDecimal = setScale(0, RoundingMode.HALF_UP)
}

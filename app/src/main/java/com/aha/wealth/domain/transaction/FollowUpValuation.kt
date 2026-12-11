package com.aha.wealth.domain.transaction

import com.aha.wealth.domain.asset.Currencies
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationMath
import com.aha.wealth.domain.asset.ValuationSource
import java.math.BigDecimal
import java.time.LocalDate

/**
 * T7: the valuation a new transaction suggests adding with one tap. [replaces] is the current valuation when the
 * transaction is backfilled (dated before it): the offer keeps that valuation's day, so adding it replaces it (V2).
 */
sealed interface FollowUpValuation {
    val date: LocalDate
    val replaces: Valuation?

    data class Quantity(
        val quantity: BigDecimal,
        val unitPrice: BigDecimal,
        override val date: LocalDate,
        override val replaces: Valuation? = null,
    ) : FollowUpValuation {
        val value: BigDecimal get() = quantity * unitPrice
    }

    data class Value(
        val value: BigDecimal,
        override val date: LocalDate,
        override val replaces: Valuation? = null,
    ) : FollowUpValuation

    /** The valuation the switch adds: the asset's own manual valuation of [date] (T7, V2). */
    fun toValuation(
        assetId: String,
        id: String,
        createdAt: Long,
    ): Valuation {
        val (quantity, unitPrice, value) =
            when (this) {
                is Quantity -> Triple(quantity, unitPrice, ValuationMath.value(quantity, unitPrice))
                is Value -> Triple(null, null, value)
            }
        return Valuation(
            id = id,
            assetId = assetId,
            valuationDate = date,
            quantity = quantity,
            unitPrice = unitPrice,
            value = value,
            currency = Currencies.VND,
            source = ValuationSource.MANUAL,
            createdAt = createdAt,
        )
    }

    companion object {
        /** Null when the transaction asks nothing: another type, or nothing would be left. */
        fun of(
            tx: AssetTransaction,
            current: Valuation,
        ): FollowUpValuation? {
            val backfilled = tx.date.isBefore(current.valuationDate)
            val replaces = current.takeIf { backfilled }
            val date = if (backfilled) current.valuationDate else tx.date
            return when (tx.type) {
                TransactionType.BUY, TransactionType.SELL -> {
                    val held = current.quantity ?: return null
                    val traded = tx.quantity ?: return null
                    val price = (if (backfilled) current.unitPrice else tx.unitPrice) ?: return null
                    val left = if (tx.type == TransactionType.BUY) held + traded else held - traded
                    if (left.signum() > 0) Quantity(left, price, date, replaces) else null
                }

                TransactionType.DEPOSIT, TransactionType.WITHDRAW -> {
                    val left =
                        if (tx.type ==
                            TransactionType.DEPOSIT
                        ) {
                            current.value + tx.amount
                        } else {
                            current.value - tx.amount
                        }
                    if (left.signum() >= 0) Value(left, date, replaces) else null
                }

                else -> {
                    null
                }
            }
        }
    }
}

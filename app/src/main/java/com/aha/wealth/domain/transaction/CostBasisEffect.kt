package com.aha.wealth.domain.transaction

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** What T6 reads of the asset when the transaction is saved: its cost basis and current valuation. */
data class CostSnapshot(
    val costBasis: BigDecimal?,
    val quantity: BigDecimal?,
    val value: BigDecimal,
)

object CostBasisEffect {
    /** T6: how much this transaction moves the asset's cost basis; null when the asset has none. */
    fun delta(
        type: TransactionType,
        amount: BigDecimal,
        quantity: BigDecimal?,
        asset: CostSnapshot,
    ): BigDecimal? {
        val cost = asset.costBasis ?: return null
        val raw =
            when (type) {
                TransactionType.BUY, TransactionType.DEPOSIT -> {
                    amount
                }

                TransactionType.SELL -> {
                    val held = asset.quantity
                    if (held == null || held.signum() == 0 || quantity == null) {
                        BigDecimal.ZERO
                    } else {
                        -(cost * quantity).divide(held, MathContext.DECIMAL128)
                    }
                }

                TransactionType.WITHDRAW -> {
                    if (asset.value.signum() ==
                        0
                    ) {
                        -amount
                    } else {
                        -(amount * cost).divide(asset.value, MathContext.DECIMAL128)
                    }
                }

                else -> {
                    BigDecimal.ZERO
                }
            }
        return raw.max(-cost).setScale(0, RoundingMode.HALF_UP)
    }

    /** The cost basis once [delta] is given back (T8, T9), never below zero. */
    fun revert(
        costBasis: BigDecimal,
        delta: BigDecimal,
    ): BigDecimal = (costBasis - delta).max(BigDecimal.ZERO)
}

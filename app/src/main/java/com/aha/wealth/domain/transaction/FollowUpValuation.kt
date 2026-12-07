package com.aha.wealth.domain.transaction

import com.aha.wealth.domain.asset.Valuation
import java.math.BigDecimal
import java.time.LocalDate

/** T7: the valuation a new transaction suggests adding with one tap. */
sealed interface FollowUpValuation {
    val date: LocalDate

    data class Quantity(
        val quantity: BigDecimal,
        val unitPrice: BigDecimal,
        override val date: LocalDate,
    ) : FollowUpValuation {
        val value: BigDecimal get() = quantity * unitPrice
    }

    data class Value(
        val value: BigDecimal,
        override val date: LocalDate,
    ) : FollowUpValuation

    companion object {
        /** Null when the transaction asks nothing: older than [current], another type, or nothing would be left. */
        fun of(
            tx: AssetTransaction,
            current: Valuation,
        ): FollowUpValuation? {
            if (tx.date.isBefore(current.valuationDate)) return null
            return when (tx.type) {
                TransactionType.BUY, TransactionType.SELL -> {
                    val held = current.quantity ?: return null
                    val traded = tx.quantity ?: return null
                    val left = if (tx.type == TransactionType.BUY) held + traded else held - traded
                    if (left.signum() > 0 && tx.unitPrice != null) Quantity(left, tx.unitPrice, tx.date) else null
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
                    if (left.signum() >= 0) Value(left, tx.date) else null
                }

                else -> {
                    null
                }
            }
        }
    }
}

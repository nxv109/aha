package com.aha.wealth.domain.transaction

import java.time.LocalDate

/** TX-S1 as typed: numbers stay text until [TransactionRules] reads them. */
data class TransactionInput(
    val type: TransactionType?,
    val date: LocalDate,
    val quantity: String = "",
    val unitPrice: String = "",
    val fee: String = "",
    val amount: String = "",
    val counterAssetId: String? = null,
    val externalMoney: Boolean = false,
    val note: String = "",
)

/** Each one is a sentence of TX-S1. */
sealed interface TransactionError {
    data object AssetMissing : TransactionError

    data object TypeMissing : TransactionError

    /** T2, T3: the type does not suit the asset, or the asset (or the receiving one) is not tracked. */
    data object TypeNotAllowed : TransactionError

    data object QuantityInvalid : TransactionError

    data object QuantityTooPrecise : TransactionError

    data object PriceInvalid : TransactionError

    data object FeeInvalid : TransactionError

    data object FeeOverProceeds : TransactionError

    data object AmountInvalid : TransactionError

    data object CounterAssetMissing : TransactionError

    data object DateInFuture : TransactionError

    data object NoteTooLong : TransactionError
}

package com.aha.wealth.presentation.transaction

import androidx.annotation.StringRes
import com.aha.wealth.R
import com.aha.wealth.domain.transaction.TransactionError
import com.aha.wealth.domain.transaction.TransactionType

/** The spec's display name of each type. */
@get:StringRes
val TransactionType.labelRes: Int
    get() =
        when (this) {
            TransactionType.BUY -> R.string.transaction_type_buy
            TransactionType.SELL -> R.string.transaction_type_sell
            TransactionType.DEPOSIT -> R.string.transaction_type_deposit
            TransactionType.WITHDRAW -> R.string.transaction_type_withdraw
            TransactionType.TRANSFER -> R.string.transaction_type_transfer
            TransactionType.INTEREST -> R.string.transaction_type_interest
            TransactionType.DIVIDEND -> R.string.transaction_type_dividend
            TransactionType.FEE -> R.string.transaction_type_fee
            TransactionType.OTHER -> R.string.transaction_type_other
        }

/** Where TX-S1 shows an error. */
internal enum class TransactionField { ASSET, TYPE, QUANTITY, PRICE, FEE, AMOUNT, TARGET, DATE, NOTE }

private val TransactionError.field: TransactionField
    get() =
        when (this) {
            TransactionError.AssetMissing -> TransactionField.ASSET
            TransactionError.TypeMissing, TransactionError.TypeNotAllowed -> TransactionField.TYPE
            TransactionError.QuantityInvalid, TransactionError.QuantityTooPrecise -> TransactionField.QUANTITY
            TransactionError.PriceInvalid -> TransactionField.PRICE
            TransactionError.FeeInvalid, TransactionError.FeeOverProceeds -> TransactionField.FEE
            TransactionError.AmountInvalid -> TransactionField.AMOUNT
            TransactionError.CounterAssetMissing -> TransactionField.TARGET
            TransactionError.DateInFuture -> TransactionField.DATE
            TransactionError.NoteTooLong -> TransactionField.NOTE
        }

/** TypeNotAllowed only shows when the asset changed underneath (stopped meanwhile); it asks for a type again. */
@get:StringRes
private val TransactionError.messageRes: Int
    get() =
        when (this) {
            TransactionError.AssetMissing -> R.string.transaction_error_asset
            TransactionError.TypeMissing, TransactionError.TypeNotAllowed -> R.string.transaction_error_type
            TransactionError.QuantityInvalid -> R.string.transaction_error_quantity
            TransactionError.QuantityTooPrecise -> R.string.transaction_error_quantity_precise
            TransactionError.PriceInvalid -> R.string.transaction_error_price
            TransactionError.FeeInvalid -> R.string.transaction_error_fee
            TransactionError.FeeOverProceeds -> R.string.transaction_error_fee_over
            TransactionError.AmountInvalid -> R.string.transaction_error_amount
            TransactionError.CounterAssetMissing -> R.string.transaction_error_target
            TransactionError.DateInFuture -> R.string.transaction_error_date
            TransactionError.NoteTooLong -> R.string.transaction_error_note
        }

/** The message of the error [field] shows, if any. */
@StringRes
internal fun Set<TransactionError>.messageFor(field: TransactionField): Int? =
    firstOrNull { it.field == field }?.messageRes

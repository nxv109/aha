package com.aha.wealth.domain.transaction

import java.math.BigDecimal
import java.time.LocalDate

/** The nine kinds of F-013, in the order the chips show them. */
enum class TransactionType { BUY, SELL, DEPOSIT, WITHDRAW, TRANSFER, INTEREST, DIVIDEND, FEE, OTHER }

enum class TransactionStatus { ACTIVE, CANCELED }

/** One line of the transaction log; it never changes a valuation or the total (D-1, T1). */
data class AssetTransaction(
    val id: String,
    val assetId: String,
    /** The receiving asset of a [TransactionType.TRANSFER]; null for every other type. */
    val counterAssetId: String?,
    val type: TransactionType,
    val date: LocalDate,
    val quantity: BigDecimal?,
    val unitPrice: BigDecimal?,
    val fee: BigDecimal?,
    val amount: BigDecimal,
    /** BUY: new money from outside; SELL: money taken out. Always false for the other types. */
    val externalMoney: Boolean,
    /** T6: what this transaction added to (or took from) the asset's cost basis; null when it had none. */
    val costDelta: BigDecimal?,
    val currency: String,
    val note: String?,
    val status: TransactionStatus,
    val canceledAt: Long?,
    val createdAt: Long,
    val updatedAt: Long,
)

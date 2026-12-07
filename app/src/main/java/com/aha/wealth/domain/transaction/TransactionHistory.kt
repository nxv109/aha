package com.aha.wealth.domain.transaction

import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.platform.Platform
import java.math.BigDecimal
import java.time.YearMonth

/** One line of H-S1 and of S7's card, with the names it shows and how T5 counts it. */
data class TransactionRow(
    val transaction: AssetTransaction,
    val assetName: String,
    val unit: AssetUnit?,
    val platformName: String,
    /** The receiving asset of a transfer, null for any other type. */
    val targetName: String?,
    val cashFlow: CashFlow,
)

/** A month of H-S1, newest rows first, with its T5 totals. */
data class TransactionMonth(
    val month: YearMonth,
    val deposits: BigDecimal,
    val withdrawals: BigDecimal,
    val rows: List<TransactionRow>,
)

data class TransactionHistory(
    val months: List<TransactionMonth>,
    /** The platforms the period's transactions touch, for the filter sheet. */
    val platforms: List<Platform>,
    /** Whether any transaction exists at all, to tell an empty app from an empty filter. */
    val hasAny: Boolean,
) {
    val count: Int get() = months.sumOf { it.rows.size }
}

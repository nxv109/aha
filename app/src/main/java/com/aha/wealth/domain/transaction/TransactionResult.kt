package com.aha.wealth.domain.transaction

sealed interface TransactionResult {
    /** [followUp] is the valuation T7 offers to add, or null when it offers none. */
    data class Saved(
        val transaction: AssetTransaction,
        val followUp: FollowUpValuation? = null,
    ) : TransactionResult

    data class Invalid(
        val errors: Set<TransactionError>,
    ) : TransactionResult

    /** The asset or the transaction no longer exists. */
    data object NotFound : TransactionResult
}

package com.aha.wealth.domain.transaction

import com.aha.wealth.domain.asset.Valuation

sealed interface TransactionResult {
    /** [followUp] is the valuation T7 offers to add, or null; [valuation] is the one added with the switch on. */
    data class Saved(
        val transaction: AssetTransaction,
        val followUp: FollowUpValuation? = null,
        val valuation: Valuation? = null,
    ) : TransactionResult

    data class Invalid(
        val errors: Set<TransactionError>,
    ) : TransactionResult

    /** The asset or the transaction no longer exists. */
    data object NotFound : TransactionResult

    /** T8, T9: a canceled transaction is neither edited nor canceled again. */
    data object AlreadyCanceled : TransactionResult
}

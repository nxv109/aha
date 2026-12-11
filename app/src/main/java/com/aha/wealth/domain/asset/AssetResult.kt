package com.aha.wealth.domain.asset

sealed interface AssetResult {
    data class Saved(
        val id: String,
    ) : AssetResult

    data class Invalid(
        val errors: Set<AssetError>,
    ) : AssetResult

    /** The asset to change no longer exists. */
    data object Missing : AssetResult
}

sealed interface AssetError {
    data object NameEmpty : AssetError

    data object NameTooLong : AssetError

    data object NameTaken : AssetError

    data object CategoryUnknown : AssetError

    /** G8: the group was archived while the form was open. */
    data object CategoryUnavailable : AssetError

    data object MethodNotAllowed : AssetError

    data object UnitInvalid : AssetError

    data object UnitLocked : AssetError

    data object PlatformMissing : AssetError

    data object PlatformUnavailable : AssetError

    data object QuantityInvalid : AssetError

    data object QuantityTooPrecise : AssetError

    data object PriceInvalid : AssetError

    data object AmountInvalid : AssetError

    /** A valuation's total value: a whole number of 0 or more (V1; creating an asset still needs more than 0). */
    data object ValuationAmountInvalid : AssetError

    data object CostBasisInvalid : AssetError

    data object DateInFuture : AssetError

    /** V2: another valuation of the same asset already has this date. */
    data object DateTaken : AssetError

    data object NoteTooLong : AssetError

    /** M5 on a new asset: goal shares are whole 1–100, add up to at most 100, and go only to active goals. */
    data object AllocationRejected : AssetError
}

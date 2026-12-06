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

    data object MethodNotAllowed : AssetError

    data object UnitInvalid : AssetError

    data object UnitLocked : AssetError

    data object PlatformMissing : AssetError

    data object PlatformUnavailable : AssetError

    data object QuantityInvalid : AssetError

    data object QuantityTooPrecise : AssetError

    data object PriceInvalid : AssetError

    data object AmountInvalid : AssetError

    data object CostBasisInvalid : AssetError

    data object DateInFuture : AssetError

    data object NoteTooLong : AssetError
}

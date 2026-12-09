package com.aha.wealth.domain.csvimport

/** C2–C6: why a row of an import cannot be saved; one row may have several. Each maps to one sentence of I-S2. */
sealed interface RowError {
    data object NameEmpty : RowError

    data object NameTooLong : RowError

    data object CategoryMissing : RowError

    data class UnknownCategory(
        val name: String,
    ) : RowError

    data class ArchivedCategory(
        val name: String,
    ) : RowError

    data object PlatformMissing : RowError

    data object PlatformNameTooLong : RowError

    data class ArchivedPlatform(
        val name: String,
    ) : RowError

    data class BadPlatformType(
        val text: String,
    ) : RowError

    data class BadMethod(
        val text: String,
    ) : RowError

    data class MethodNotAllowed(
        val category: String,
    ) : RowError

    data object UnitMissing : RowError

    data class BadUnit(
        val text: String,
    ) : RowError

    data object QuantityMissing : RowError

    data object QuantityInvalid : RowError

    data object QuantityTooPrecise : RowError

    data object PriceMissing : RowError

    data object PriceInvalid : RowError

    data object ValueMissing : RowError

    data object ValueInvalid : RowError

    data object CostBasisInvalid : RowError

    data object NoteTooLong : RowError

    data class BadDate(
        val text: String,
    ) : RowError

    data object DateInFuture : RowError

    data class BadNumber(
        val text: String,
    ) : RowError

    data object NameTaken : RowError

    data class DuplicateOf(
        val line: Int,
    ) : RowError
}

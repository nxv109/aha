package com.aha.wealth.domain.goal.allocation

sealed interface AllocationResult {
    data object Saved : AllocationResult

    data class Invalid(
        val error: AllocationError,
    ) : AllocationResult

    /** The goal, the asset or the allocation is gone. */
    data object Missing : AllocationResult
}

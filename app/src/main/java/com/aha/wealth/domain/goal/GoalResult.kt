package com.aha.wealth.domain.goal

sealed interface GoalResult {
    data class Saved(
        val id: String,
    ) : GoalResult

    data class Invalid(
        val errors: Set<GoalError>,
    ) : GoalResult

    data object Missing : GoalResult
}

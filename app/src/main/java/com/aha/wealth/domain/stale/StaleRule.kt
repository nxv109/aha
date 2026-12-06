package com.aha.wealth.domain.stale

import com.aha.wealth.domain.asset.AssetStatus
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object StaleRule {
    /** S1: calendar days from the current valuation's date to [today]; a valuation recorded today is 0 days old. */
    fun ageDays(
        currentDate: LocalDate,
        today: LocalDate,
    ): Int = ChronoUnit.DAYS.between(currentDate, today).toInt()

    /** S2: the age when a tracked asset is older than its group's threshold, or null when it is not stale. */
    fun staleDays(
        status: AssetStatus,
        currentDate: LocalDate,
        thresholdDays: Int,
        today: LocalDate,
    ): Int? {
        if (status != AssetStatus.TRACKED) return null
        return ageDays(currentDate, today).takeIf { it > thresholdDays }
    }
}

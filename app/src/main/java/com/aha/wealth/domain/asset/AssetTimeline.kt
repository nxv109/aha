package com.aha.wealth.domain.asset

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** One valuation of an asset, as F-010 needs it: its day and its value. */
data class DatedValue(
    val date: LocalDate,
    val value: BigDecimal,
)

/**
 * Every valuation of one asset, sorted by date then by creation, with what W4 of F-010 needs to tell whether the
 * asset counted on a day.
 */
data class AssetTimeline(
    val assetId: String,
    val status: AssetStatus,
    val stoppedAt: Long?,
    val valuations: List<DatedValue>,
) {
    /** W3: the value of the last valuation dated on or before [day]; null when there is none yet. */
    fun valueAt(day: LocalDate): BigDecimal? {
        // Binary search for the last index dated on or before [day], so 100 assets × 120 months stay cheap.
        var low = 0
        var high = valuations.size
        while (low < high) {
            val middle = (low + high) ushr 1
            if (valuations[middle].date.isAfter(day)) high = middle else low = middle + 1
        }
        return valuations.getOrNull(low - 1)?.value
    }

    /** W4: counted on [day] when it has a valuation by then and was not stopped on or before [day]. */
    fun countedAt(
        day: LocalDate,
        zone: ZoneId,
    ): Boolean {
        if (valuations.firstOrNull()?.date?.isAfter(day) != false) return false
        val stoppedDay = stoppedOn(zone)
        return !(status == AssetStatus.STOPPED && stoppedDay != null && !stoppedDay.isAfter(day))
    }

    private fun stoppedOn(zone: ZoneId): LocalDate? =
        stoppedAt?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
}

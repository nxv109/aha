package com.aha.wealth.domain.stale

import com.aha.wealth.domain.asset.SharePercent
import java.math.BigDecimal

/** S4: how many tracked assets are stale, what they are worth and their share of the total. */
data class StaleSummary(
    val count: Int,
    val value: BigDecimal,
    val percent: BigDecimal,
) {
    companion object {
        private val ZERO_PERCENT = BigDecimal("0.0")

        /** [staleValues] are the current values of the stale assets; no stale asset means no summary. */
        fun of(
            staleValues: List<BigDecimal>,
            total: BigDecimal,
        ): StaleSummary? {
            if (staleValues.isEmpty()) return null
            val value = staleValues.fold(BigDecimal.ZERO, BigDecimal::add)
            return StaleSummary(staleValues.size, value, SharePercent.of(value, total) ?: ZERO_PERCENT)
        }
    }
}

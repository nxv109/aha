package com.aha.wealth.domain.dashboard

import com.aha.wealth.domain.asset.AssetGroup
import com.aha.wealth.domain.asset.SharePercent
import com.aha.wealth.domain.platform.PlatformListItem
import com.aha.wealth.domain.stale.StaleSummary
import java.math.BigDecimal
import java.time.LocalDate

/** S0 of F-007: the total of tracked assets (D1), its latest date (D2) and its shares by group and platform. */
data class Dashboard(
    val total: BigDecimal,
    val lastValuationDate: LocalDate?,
    val byCategory: List<AssetGroup>,
    val byPlatform: List<PlatformListItem>,
    val hasStoppedOnly: Boolean,
    /** D7: null before the first quick update or when no asset counted on the day before it. */
    val change: TotalChange? = null,
    /** F-008, S4: the tracked assets older than their group's threshold; null when there is none. */
    val stale: StaleSummary? = null,
) {
    /** No tracked asset: S0 shows its empty state. */
    val isEmpty: Boolean get() = byCategory.isEmpty()
}

/** D7: the total now minus the total on the day before the quick update of [quickUpdateDate]. */
data class TotalChange(
    val amount: BigDecimal,
    val percent: BigDecimal?,
    val quickUpdateDate: LocalDate,
) {
    companion object {
        fun between(
            total: BigDecimal,
            baseline: ChangeBaseline,
        ): TotalChange {
            val amount = total.subtract(baseline.total)
            return TotalChange(amount, SharePercent.of(amount, baseline.total), baseline.quickUpdateDate)
        }
    }
}

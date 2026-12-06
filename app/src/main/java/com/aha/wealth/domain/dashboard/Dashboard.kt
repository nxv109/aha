package com.aha.wealth.domain.dashboard

import com.aha.wealth.domain.asset.AssetGroup
import com.aha.wealth.domain.platform.Platform
import com.aha.wealth.domain.platform.PlatformHoldings
import java.math.BigDecimal
import java.time.LocalDate

/** S0 of F-007: the total of tracked assets (D1), its latest date (D2) and its shares by group and platform. */
data class Dashboard(
    val total: BigDecimal,
    val lastValuationDate: LocalDate?,
    val byCategory: List<AssetGroup>,
    val byPlatform: List<PlatformShare>,
    val hasStoppedOnly: Boolean,
) {
    /** No tracked asset: S0 shows its empty state. */
    val isEmpty: Boolean get() = byCategory.isEmpty()
}

/** D4: what one platform holds in tracked assets and its share of the total. */
data class PlatformShare(
    val platform: Platform,
    val holdings: PlatformHoldings,
    val sharePercent: BigDecimal?,
)

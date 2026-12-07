package com.aha.wealth.domain.quickupdate

import java.math.BigDecimal

/**
 * F-022 (F-013 T10): an edited total-value row of an invested group that moved more than U11's 20 %, which S9 asks
 * about as a deposit ([change] above 0) or a withdrawal.
 */
data class BigSwing(
    val assetId: String,
    val assetName: String,
    val before: BigDecimal,
    val after: BigDecimal,
    val change: BigDecimal,
    val percent: BigDecimal,
)

package com.aha.wealth.domain.platform

import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal

interface PlatformUsageReader {
    fun observeHoldings(): Flow<Map<String, PlatformHoldings>>
}

data class PlatformHoldings(
    val totalValue: BigDecimal,
    val assetCount: Int,
) {
    companion object {
        val NONE = PlatformHoldings(BigDecimal.ZERO, 0)
    }
}

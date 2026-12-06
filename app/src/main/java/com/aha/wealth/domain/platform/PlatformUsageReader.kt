package com.aha.wealth.domain.platform

import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal

interface PlatformUsageReader {
    fun observeHoldings(): Flow<Map<String, PlatformHoldings>>

    suspend fun activeAssetCount(platformId: String): Int

    suspend fun hasAnyAsset(platformId: String): Boolean
}

/** What a platform holds in tracked assets; [categoryIds] are its groups, largest value first. */
data class PlatformHoldings(
    val totalValue: BigDecimal,
    val assetCount: Int,
    val categoryIds: List<String> = emptyList(),
) {
    companion object {
        val NONE = PlatformHoldings(BigDecimal.ZERO, 0)
    }
}

package com.aha.wealth.domain.platform

import com.aha.wealth.domain.asset.AssetCategory
import com.aha.wealth.domain.asset.AssetWithValue
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal

interface PlatformUsageReader {
    fun observeHoldings(): Flow<Map<String, PlatformHoldings>>

    suspend fun activeAssetCount(platformId: String): Int

    suspend fun hasAnyAsset(platformId: String): Boolean
}

/** What a platform holds in tracked assets; [categories] are its groups, largest value first. */
data class PlatformHoldings(
    val totalValue: BigDecimal,
    val assetCount: Int,
    val categories: List<AssetCategory> = emptyList(),
) {
    companion object {
        val NONE = PlatformHoldings(BigDecimal.ZERO, 0)

        /** A10 / D4 of F-007: what [assets] add up to; equal groups follow the group order. */
        fun of(
            assets: List<AssetWithValue>,
            categories: Map<String, AssetCategory>,
        ): PlatformHoldings {
            val totals =
                assets
                    .groupBy { it.asset.categoryId }
                    .mapValues { (_, inCategory) -> inCategory.sumOf { it.current.value } }
            val ordered =
                totals.keys
                    .map { categories[it] ?: AssetCategory.unknown(it) }
                    .sortedWith(compareByDescending<AssetCategory> { totals.getValue(it.id) }.thenBy { it.sortOrder })
            return PlatformHoldings(assets.sumOf { it.current.value }, assets.size, ordered)
        }
    }
}

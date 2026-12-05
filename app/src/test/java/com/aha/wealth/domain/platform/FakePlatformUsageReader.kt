package com.aha.wealth.domain.platform

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class FakePlatformUsageReader(
    private val holdings: Map<String, PlatformHoldings> = emptyMap(),
    private val activeAssets: Map<String, Int> = emptyMap(),
    private val withAssetHistory: Set<String> = emptySet(),
) : PlatformUsageReader {
    override fun observeHoldings(): Flow<Map<String, PlatformHoldings>> = flowOf(holdings)

    override suspend fun activeAssetCount(platformId: String): Int = activeAssets[platformId] ?: 0

    override suspend fun hasAnyAsset(platformId: String): Boolean =
        platformId in withAssetHistory || (activeAssets[platformId] ?: 0) > 0
}

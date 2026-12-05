package com.aha.wealth.data.platform

import com.aha.wealth.domain.platform.PlatformHoldings
import com.aha.wealth.domain.platform.PlatformUsageReader
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject

class NoAssetsPlatformUsageReader @Inject constructor() : PlatformUsageReader {
    override fun observeHoldings(): Flow<Map<String, PlatformHoldings>> = flowOf(emptyMap())

    override suspend fun activeAssetCount(platformId: String): Int = 0

    override suspend fun hasAnyAsset(platformId: String): Boolean = false
}

package com.aha.wealth.data.asset

import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.platform.PlatformHoldings
import com.aha.wealth.domain.platform.PlatformUsageReader
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/** A10: what each platform holds, read from the assets (only tracked assets count towards totals). */
class RoomPlatformUsageReader @Inject constructor(
    private val dao: AssetDao,
    private val categoryDao: CategoryDao,
) : PlatformUsageReader {
    override fun observeHoldings(): Flow<Map<String, PlatformHoldings>> =
        combine(dao.observeAllWithCurrentValuation(), categoryDao.observeAll()) { rows, categoryRows ->
            val categories = categoryRows.associate { it.id to it.toDomain() }
            rows
                .map { it.toDomain() }
                .filter { it.asset.status == AssetStatus.TRACKED }
                .groupBy { it.asset.platformId }
                .mapValues { (_, assets) -> PlatformHoldings.of(assets, categories) }
        }

    override suspend fun activeAssetCount(platformId: String): Int = dao.trackedCount(platformId)

    override suspend fun hasAnyAsset(platformId: String): Boolean = dao.hasAnyAsset(platformId)
}

package com.aha.wealth.data.asset

import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.AssetWithValue
import com.aha.wealth.domain.asset.DefaultAssetCategories
import com.aha.wealth.domain.platform.PlatformHoldings
import com.aha.wealth.domain.platform.PlatformUsageReader
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** A10: what each platform holds, read from the assets (only tracked assets count towards totals). */
class RoomPlatformUsageReader @Inject constructor(
    private val dao: AssetDao,
) : PlatformUsageReader {
    override fun observeHoldings(): Flow<Map<String, PlatformHoldings>> =
        dao.observeAllWithCurrentValuation().map { rows ->
            rows
                .map { it.toDomain() }
                .filter { it.asset.status == AssetStatus.TRACKED }
                .groupBy { it.asset.platformId }
                .mapValues { (_, assets) -> holdingsOf(assets) }
        }

    override suspend fun activeAssetCount(platformId: String): Int = dao.trackedCount(platformId)

    override suspend fun hasAnyAsset(platformId: String): Boolean = dao.hasAnyAsset(platformId)

    private fun holdingsOf(assets: List<AssetWithValue>): PlatformHoldings {
        val byCategory =
            assets
                .groupBy { it.asset.categoryId }
                .mapValues { (_, inCategory) -> inCategory.sumOf { it.current.value } }
        val categoryIds =
            byCategory.keys.sortedWith(
                compareByDescending<String> { byCategory.getValue(it) }.thenBy { id ->
                    DefaultAssetCategories.all.indexOfFirst { it.id == id }.takeIf { it >= 0 } ?: Int.MAX_VALUE
                },
            )
        return PlatformHoldings(assets.sumOf { it.current.value }, assets.size, categoryIds)
    }
}

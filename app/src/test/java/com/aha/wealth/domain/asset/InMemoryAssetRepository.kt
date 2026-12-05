package com.aha.wealth.domain.asset

import com.aha.wealth.core.common.NameNormalizer

class InMemoryAssetRepository(
    initial: List<Asset> = emptyList(),
) : AssetRepository {
    val assets = initial.toMutableList()
    val valuations = mutableListOf<Valuation>()

    override suspend fun findTrackedByName(
        platformId: String,
        nameKey: String,
    ): Asset? =
        assets.firstOrNull {
            it.platformId == platformId && it.status == AssetStatus.TRACKED && NameNormalizer.key(it.name) == nameKey
        }

    override suspend fun create(
        asset: Asset,
        firstValuation: Valuation,
    ) {
        assets += asset
        valuations += firstValuation
    }
}

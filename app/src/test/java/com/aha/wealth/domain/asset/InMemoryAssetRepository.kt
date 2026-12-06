package com.aha.wealth.domain.asset

import com.aha.wealth.core.common.NameNormalizer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class InMemoryAssetRepository(
    initial: List<Asset> = emptyList(),
    initialValuations: List<Valuation> = emptyList(),
) : AssetRepository {
    private val assetFlow = MutableStateFlow(initial)
    private val valuationFlow = MutableStateFlow(initialValuations)

    val assets: List<Asset> get() = assetFlow.value
    val valuations: List<Valuation> get() = valuationFlow.value

    private val newestFirst = compareByDescending<Valuation> { it.valuationDate }.thenByDescending { it.createdAt }

    override fun observeAll(): Flow<List<AssetWithValue>> =
        combine(assetFlow, valuationFlow) { assets, valuations ->
            assets.mapNotNull { asset ->
                valuations
                    .filter { it.assetId == asset.id }
                    .minWithOrNull(
                        newestFirst,
                    )?.let { AssetWithValue(asset, it) }
            }
        }

    override fun observeById(id: String): Flow<AssetWithValue?> =
        observeAll().map { all ->
            all.firstOrNull {
                it.asset.id ==
                    id
            }
        }

    override fun observeValuations(assetId: String): Flow<List<Valuation>> =
        valuationFlow.map { all -> all.filter { it.assetId == assetId }.sortedWith(newestFirst) }

    override suspend fun get(id: String): Asset? = assets.firstOrNull { it.id == id }

    override suspend fun valuationCount(assetId: String): Int = valuations.count { it.assetId == assetId }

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
        assetFlow.update { it + asset }
        valuationFlow.update { it + firstValuation }
    }

    override suspend fun update(asset: Asset) {
        assetFlow.update { list -> list.map { if (it.id == asset.id) asset else it } }
    }

    override suspend fun delete(id: String) {
        assetFlow.update { list -> list.filterNot { it.id == id } }
        valuationFlow.update { list -> list.filterNot { it.assetId == id } }
    }
}

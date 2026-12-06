package com.aha.wealth.data.asset

import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.asset.AssetWithValue
import com.aha.wealth.domain.asset.Valuation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomAssetRepository @Inject constructor(
    private val dao: AssetDao,
) : AssetRepository {
    override fun observeAll(): Flow<List<AssetWithValue>> =
        dao.observeAllWithCurrentValuation().map { rows -> rows.map { it.toDomain() } }

    override fun observeById(id: String): Flow<AssetWithValue?> =
        dao.observeWithCurrentValuation(id).map { it?.toDomain() }

    override fun observeValuations(assetId: String): Flow<List<Valuation>> =
        dao.observeValuations(assetId).map { rows -> rows.map { it.toDomain() } }

    override suspend fun get(id: String): Asset? = dao.getAsset(id)?.toDomain()

    override suspend fun valuationCount(assetId: String): Int = dao.valuationCount(assetId)

    override suspend fun findTrackedByName(
        platformId: String,
        nameKey: String,
    ): Asset? = dao.findTrackedByName(platformId, nameKey)?.toDomain()

    override suspend fun create(
        asset: Asset,
        firstValuation: Valuation,
    ) = dao.insertAssetWithValuation(asset.toEntity(), firstValuation.toEntity())

    override suspend fun update(asset: Asset) = dao.updateAsset(asset.toEntity())

    override suspend fun delete(id: String) = dao.deleteAsset(id)
}

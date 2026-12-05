package com.aha.wealth.domain.asset

import kotlinx.coroutines.flow.Flow

interface AssetRepository {
    fun observeAll(): Flow<List<AssetWithValue>>

    fun observeById(id: String): Flow<AssetWithValue?>

    fun observeValuations(assetId: String): Flow<List<Valuation>>

    suspend fun valuationCount(assetId: String): Int

    suspend fun findTrackedByName(
        platformId: String,
        nameKey: String,
    ): Asset?

    suspend fun create(
        asset: Asset,
        firstValuation: Valuation,
    )
}

data class AssetWithValue(
    val asset: Asset,
    val current: Valuation,
)

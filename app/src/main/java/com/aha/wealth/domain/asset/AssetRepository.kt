package com.aha.wealth.domain.asset

interface AssetRepository {
    suspend fun findTrackedByName(
        platformId: String,
        nameKey: String,
    ): Asset?

    suspend fun create(
        asset: Asset,
        firstValuation: Valuation,
    )
}

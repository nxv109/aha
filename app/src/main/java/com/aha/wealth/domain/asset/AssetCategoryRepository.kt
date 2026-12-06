package com.aha.wealth.domain.asset

import kotlinx.coroutines.flow.Flow

interface AssetCategoryRepository {
    /** Every group, default and custom, archived included, by sort order. */
    fun observeAll(): Flow<List<AssetCategory>>

    suspend fun get(id: String): AssetCategory?
}

package com.aha.wealth.domain.asset

import com.aha.wealth.core.common.NameNormalizer
import kotlinx.coroutines.flow.Flow

interface AssetCategoryRepository {
    /** Every group, default and custom, archived included, by sort order. */
    fun observeAll(): Flow<List<AssetCategory>>

    suspend fun get(id: String): AssetCategory?

    /** The group, default or custom, whose name has this [NameNormalizer] key. */
    suspend fun findByNameKey(nameKey: String): AssetCategory?

    suspend fun maxSortOrder(): Int

    suspend fun insert(category: AssetCategory)

    suspend fun update(category: AssetCategory)
}

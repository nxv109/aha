package com.aha.wealth.data.asset

import com.aha.wealth.domain.asset.AssetCategory
import com.aha.wealth.domain.asset.AssetCategoryRepository
import com.aha.wealth.domain.asset.AssetCategoryStatus
import com.aha.wealth.domain.asset.DefaultAssetCategories
import com.aha.wealth.domain.asset.ValuationMethod
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomAssetCategoryRepository @Inject constructor(
    private val dao: CategoryDao,
) : AssetCategoryRepository {
    override fun observeAll(): Flow<List<AssetCategory>> = dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun get(id: String): AssetCategory? = dao.getById(id)?.toDomain()
}

/** A default group takes its units from the code; a custom group gets "đơn vị" (F-004). */
internal fun AssetCategoryEntity.toDomain() =
    AssetCategory(
        id = id,
        defaultMethod = ValuationMethod.valueOf(defaultMethod),
        units =
            if (isDefault) {
                DefaultAssetCategories.byId(id)?.units.orEmpty()
            } else {
                AssetCategory.CUSTOM_UNITS
            },
        isDefault = isDefault,
        name = name,
        status = AssetCategoryStatus.valueOf(status),
        sortOrder = sortOrder,
        archivedAt = archivedAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

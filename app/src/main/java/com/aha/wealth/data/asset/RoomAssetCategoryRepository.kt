package com.aha.wealth.data.asset

import com.aha.wealth.core.common.NameNormalizer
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

    override suspend fun findByNameKey(nameKey: String): AssetCategory? = dao.findByNameKey(nameKey)?.toDomain()

    override suspend fun maxSortOrder(): Int = dao.maxSortOrder() ?: 0

    override suspend fun insert(category: AssetCategory) = dao.insert(category.toEntity())

    override suspend fun update(category: AssetCategory) = dao.update(category.toEntity())

    override suspend fun updateAll(categories: List<AssetCategory>) = dao.updateAll(categories.map { it.toEntity() })

    override suspend fun delete(categoryId: String) = dao.deleteById(categoryId)

    override suspend fun trackedAssetCount(categoryId: String): Int = dao.countTrackedAssets(categoryId)

    override suspend fun assetCount(categoryId: String): Int = dao.countAssets(categoryId)
}

/** Only custom groups are written; their key comes from the name the owner typed. */
internal fun AssetCategory.toEntity() =
    AssetCategoryEntity(
        id = id,
        isDefault = isDefault,
        name = name,
        defaultMethod = defaultMethod.name,
        sortOrder = sortOrder,
        nameKey = NameNormalizer.key(name.orEmpty()),
        status = status.name,
        archivedAt = archivedAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
        staleAfterDays = staleAfterDays,
        countsAsInvestment = countsAsInvestment,
    )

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
        staleAfterDays = staleAfterDays,
        countsAsInvestment = countsAsInvestment,
    )

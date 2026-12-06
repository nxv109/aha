package com.aha.wealth.domain.asset

import com.aha.wealth.core.common.NameNormalizer
import com.aha.wealth.core.database.DefaultCategorySeed
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class InMemoryAssetCategoryRepository(
    initial: List<AssetCategory> = DefaultAssetCategories.all,
    private val assets: List<Asset> = emptyList(),
) : AssetCategoryRepository {
    private val flow = MutableStateFlow(initial)

    val categories: List<AssetCategory> get() = flow.value

    override fun observeAll(): Flow<List<AssetCategory>> = flow.map { list -> list.sortedBy { it.sortOrder } }

    override suspend fun get(id: String): AssetCategory? = flow.value.firstOrNull { it.id == id }

    override suspend fun findByNameKey(nameKey: String): AssetCategory? =
        flow.value.firstOrNull { keyOf(it) == nameKey }

    override suspend fun maxSortOrder(): Int = flow.value.maxOfOrNull { it.sortOrder } ?: 0

    override suspend fun insert(category: AssetCategory) = flow.update { it + category }

    override suspend fun update(category: AssetCategory) =
        flow.update { list -> list.map { if (it.id == category.id) category else it } }

    override suspend fun updateAll(categories: List<AssetCategory>) {
        val byId = categories.associateBy { it.id }
        flow.update { list -> list.map { byId[it.id] ?: it } }
    }

    override suspend fun delete(categoryId: String) {
        check(assetCount(categoryId) == 0) { "FOREIGN KEY constraint failed" }
        flow.update { list -> list.filterNot { it.id == categoryId } }
    }

    override suspend fun trackedAssetCount(categoryId: String): Int =
        assets.count { it.categoryId == categoryId && it.status == AssetStatus.TRACKED }

    override suspend fun assetCount(categoryId: String): Int = assets.count { it.categoryId == categoryId }

    /** Like the database: a default group's key is that of its Vietnamese label. */
    private fun keyOf(category: AssetCategory): String =
        if (category.isDefault) {
            DefaultCategorySeed.rows.first { it.id == category.id }.nameKey
        } else {
            NameNormalizer.key(category.name.orEmpty())
        }
}

fun defaultCategory(id: String): AssetCategory = checkNotNull(DefaultAssetCategories.byId(id))

/** A custom group as the owner would create it (F-004): unit "đơn vị", sort order from 100. */
fun customCategory(
    id: String,
    name: String,
    method: ValuationMethod = ValuationMethod.TOTAL_VALUE,
    status: AssetCategoryStatus = AssetCategoryStatus.ACTIVE,
    sortOrder: Int = 100,
) = AssetCategory(
    id = id,
    defaultMethod = method,
    units = AssetCategory.CUSTOM_UNITS,
    isDefault = false,
    name = name,
    status = status,
    sortOrder = sortOrder,
    archivedAt = if (status == AssetCategoryStatus.ARCHIVED) 1L else null,
)

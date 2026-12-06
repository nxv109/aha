package com.aha.wealth.domain.asset

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class InMemoryAssetCategoryRepository(
    initial: List<AssetCategory> = DefaultAssetCategories.all,
) : AssetCategoryRepository {
    private val flow = MutableStateFlow(initial)

    val categories: List<AssetCategory> get() = flow.value

    override fun observeAll(): Flow<List<AssetCategory>> = flow.map { list -> list.sortedBy { it.sortOrder } }

    override suspend fun get(id: String): AssetCategory? = flow.value.firstOrNull { it.id == id }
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
)

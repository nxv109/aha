package com.aha.wealth.domain.asset

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

data class CategoryListItem(
    val category: AssetCategory,
    /** Assets still tracked in the group; stopped ones are not counted (S8). */
    val trackedCount: Int,
)

data class CategoryGroups(
    val active: List<CategoryListItem>,
    val archived: List<CategoryListItem>,
)

/** S8: the owner's groups, the nine default ones left out. */
class ObserveCategoriesUseCase @Inject constructor(
    private val categories: AssetCategoryRepository,
    private val assets: AssetRepository,
) {
    operator fun invoke(): Flow<CategoryGroups> =
        combine(categories.observeAll(), assets.observeAll()) { all, held ->
            val tracked =
                held
                    .filter { it.asset.status == AssetStatus.TRACKED }
                    .groupingBy { it.asset.categoryId }
                    .eachCount()
            val items =
                all
                    .filterNot { it.isDefault }
                    .sortedBy { it.sortOrder }
                    .map { CategoryListItem(it, tracked[it.id] ?: 0) }
            val (active, archived) = items.partition { it.category.status == AssetCategoryStatus.ACTIVE }
            CategoryGroups(active, archived)
        }
}

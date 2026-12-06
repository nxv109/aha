package com.aha.wealth.domain.asset

import com.aha.wealth.core.common.Clock
import javax.inject.Inject

sealed interface CategoryActionResult {
    data object Done : CategoryActionResult

    data object NotFound : CategoryActionResult

    /** The nine default groups are never archived nor deleted. */
    data object NotEditable : CategoryActionResult

    /** G5: tracked assets keep the group from being archived. */
    data class TrackedAssetsRemain(
        val count: Int,
    ) : CategoryActionResult

    /** G7: a group that ever held an asset stays, archived at most. */
    data object HasAssetHistory : CategoryActionResult
}

/** G5: only a group with no tracked asset is archived. */
class ArchiveCategoryUseCase @Inject constructor(
    private val repository: AssetCategoryRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(categoryId: String): CategoryActionResult {
        val category = repository.customGroup(categoryId) { return it }
        if (category.status == AssetCategoryStatus.ARCHIVED) return CategoryActionResult.Done
        val tracked = repository.trackedAssetCount(categoryId)
        if (tracked > 0) return CategoryActionResult.TrackedAssetsRemain(tracked)
        val now = clock.nowMillis()
        repository.update(category.copy(status = AssetCategoryStatus.ARCHIVED, archivedAt = now, updatedAt = now))
        return CategoryActionResult.Done
    }
}

/** G6: always allowed, since G2–G3 keep names apart. */
class RestoreCategoryUseCase @Inject constructor(
    private val repository: AssetCategoryRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(categoryId: String): CategoryActionResult {
        val category = repository.customGroup(categoryId) { return it }
        if (category.status == AssetCategoryStatus.ACTIVE) return CategoryActionResult.Done
        repository.update(
            category.copy(status = AssetCategoryStatus.ACTIVE, archivedAt = null, updatedAt = clock.nowMillis()),
        )
        return CategoryActionResult.Done
    }
}

/** G7: only a group that never held an asset is removed. */
class DeleteCategoryUseCase @Inject constructor(
    private val repository: AssetCategoryRepository,
) {
    suspend operator fun invoke(categoryId: String): CategoryActionResult {
        repository.customGroup(categoryId) { return it }
        if (repository.assetCount(categoryId) > 0) return CategoryActionResult.HasAssetHistory
        repository.delete(categoryId)
        return CategoryActionResult.Done
    }
}

/** The custom group [categoryId] names, or the refusal handed to [orElse]. */
private suspend inline fun AssetCategoryRepository.customGroup(
    categoryId: String,
    orElse: (CategoryActionResult) -> Nothing,
): AssetCategory {
    val category = get(categoryId) ?: orElse(CategoryActionResult.NotFound)
    if (category.isDefault) orElse(CategoryActionResult.NotEditable)
    return category
}

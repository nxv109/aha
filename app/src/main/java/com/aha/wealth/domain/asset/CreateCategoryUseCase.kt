package com.aha.wealth.domain.asset

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.IdGenerator
import com.aha.wealth.core.common.NameNormalizer
import javax.inject.Inject

/** G1–G3: a new custom group, after the default groups and every group created before it. */
class CreateCategoryUseCase @Inject constructor(
    private val repository: AssetCategoryRepository,
    private val idGenerator: IdGenerator,
    private val clock: Clock,
) {
    suspend operator fun invoke(input: CategoryInput): CategoryResult {
        val name = NameNormalizer.displayName(input.name)
        CategoryValidation.nameError(name)?.let { return CategoryResult.Invalid(it) }
        repository.findByNameKey(NameNormalizer.key(name))?.let { return CategoryResult.Invalid(it.asNameConflict()) }

        val now = clock.nowMillis()
        val category =
            AssetCategory(
                id = idGenerator.newId(),
                defaultMethod = input.defaultMethod,
                units = AssetCategory.CUSTOM_UNITS,
                isDefault = false,
                name = name,
                status = AssetCategoryStatus.ACTIVE,
                sortOrder = maxOf(FIRST_CUSTOM_SORT_ORDER, repository.maxSortOrder() + 1),
                archivedAt = null,
                createdAt = now,
                updatedAt = now,
                countsAsInvestment = input.countsAsInvestment,
            )
        repository.insert(category)
        return CategoryResult.Saved(category.id)
    }

    private companion object {
        const val FIRST_CUSTOM_SORT_ORDER = 100
    }
}

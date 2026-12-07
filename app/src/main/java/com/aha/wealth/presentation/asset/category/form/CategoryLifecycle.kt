package com.aha.wealth.presentation.asset.category.form

import com.aha.wealth.domain.asset.ArchiveCategoryUseCase
import com.aha.wealth.domain.asset.DeleteCategoryUseCase
import com.aha.wealth.domain.asset.RestoreCategoryUseCase
import javax.inject.Inject

/** G5–G7 together, so S9 takes one dependency for the group's lifecycle. */
class CategoryLifecycle @Inject constructor(
    val archive: ArchiveCategoryUseCase,
    val restore: RestoreCategoryUseCase,
    val delete: DeleteCategoryUseCase,
)

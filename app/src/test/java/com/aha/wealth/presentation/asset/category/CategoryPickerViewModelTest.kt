package com.aha.wealth.presentation.asset.category

import com.aha.wealth.domain.asset.AssetCategoryStatus
import com.aha.wealth.domain.asset.DefaultAssetCategories
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.customCategory
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CategoryPickerViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun offersTheDefaultGroupsThenTheActiveCustomGroupsBySortOrder() =
        runTest {
            val repository =
                InMemoryAssetCategoryRepository(
                    DefaultAssetCategories.all +
                        customCategory("c2", "Bảo hiểm", sortOrder = 101) +
                        customCategory("c1", "Tiền điện tử", sortOrder = 100) +
                        customCategory("c3", "Cũ", status = AssetCategoryStatus.ARCHIVED, sortOrder = 102),
                )
            val viewModel = CategoryPickerViewModel(repository)
            viewModel.categories.launchIn(backgroundScope)

            val ids = viewModel.categories.first { it.isNotEmpty() }.map { it.id }

            assertEquals(DefaultAssetCategories.all.map { it.id } + listOf("c1", "c2"), ids)
        }
}

package com.aha.wealth.domain.stale

import com.aha.wealth.domain.asset.AssetCategoryStatus
import com.aha.wealth.domain.asset.DefaultAssetCategories
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.customCategory
import com.aha.wealth.domain.asset.defaultCategory
import com.aha.wealth.domain.asset.fixedAssetClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class StaleThresholdUseCasesTest {
    private val now = fixedAssetClock.nowMillis()

    private val repository =
        InMemoryAssetCategoryRepository(
            DefaultAssetCategories.all.map { if (it.id == "bond") it.copy(staleAfterDays = 90) else it } +
                customCategory("c1", "Bảo hiểm", sortOrder = 100) +
                customCategory("c2", "Crypto", status = AssetCategoryStatus.ARCHIVED, sortOrder = 101)
                    .copy(staleAfterDays = 180),
        )

    private fun daysOf(id: String) = repository.categories.first { it.id == id }.staleAfterDays

    @Test
    fun theListHasEveryActiveGroupBySortOrderWithItsThresholdAndDefault() =
        runTest {
            val thresholds = ObserveStaleThresholdsUseCase(repository)().first()

            assertEquals(
                DefaultAssetCategories.all.map { it.id } + "c1",
                thresholds.map { it.category.id },
            )
            assertEquals(90 to 365, thresholds.first { it.category.id == "bond" }.let { it.days to it.defaultDays })
            assertEquals(35 to 35, thresholds.first { it.category.id == "c1" }.let { it.days to it.defaultDays })
        }

    @Test
    fun aThresholdFromTheListIsSavedWithItsTime() =
        runTest {
            val result = SetStaleThresholdUseCase(repository, fixedAssetClock)("c1", 60)

            assertEquals(SetStaleThresholdResult.Done, result)
            assertEquals(
                60 to now,
                repository.categories.first { it.id == "c1" }.let {
                    it.staleAfterDays to
                        it.updatedAt
                },
            )
        }

    @Test
    fun aThresholdOutsideTheListIsRefusedAndNothingIsWritten() =
        runTest {
            val before = repository.categories

            assertEquals(
                SetStaleThresholdResult.NotAllowed,
                SetStaleThresholdUseCase(repository, fixedAssetClock)("c1", 30),
            )
            assertEquals(before, repository.categories)
        }

    @Test
    fun anUnknownGroupIsNotFound() =
        runTest {
            assertEquals(
                SetStaleThresholdResult.NotFound,
                SetStaleThresholdUseCase(repository, fixedAssetClock)("x", 60),
            )
        }

    @Test
    fun resetBringsEveryGroupBackToItsDefaultArchivedOnesIncluded() =
        runTest {
            ResetStaleThresholdsUseCase(repository, fixedAssetClock)()

            assertEquals(listOf(365, 35, 35), listOf(daysOf("bond"), daysOf("c2"), daysOf("c1")))
            assertEquals(now, repository.categories.first { it.id == "c2" }.updatedAt)
            assertEquals(defaultCategory("stock"), repository.categories.first { it.id == "stock" })
        }
}

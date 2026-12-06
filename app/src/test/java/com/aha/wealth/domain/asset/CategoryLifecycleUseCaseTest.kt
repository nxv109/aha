package com.aha.wealth.domain.asset

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CategoryLifecycleUseCaseTest {
    private val crypto = customCategory("c1", "Crypto")
    private val car = customCategory("c2", "Xe", status = AssetCategoryStatus.ARCHIVED, sortOrder = 101)

    private fun asset(
        id: String,
        status: AssetStatus,
    ) = storedAsset(id, id, status = status).copy(categoryId = "c1")

    private fun repository(vararg assets: Asset) =
        InMemoryAssetCategoryRepository(DefaultAssetCategories.all + crypto + car, assets.toList())

    @Test
    fun archivingAGroupWithTrackedAssetsIsRefusedWithTheirCount() =
        runTest {
            val repository = repository(asset("btc", AssetStatus.TRACKED), asset("eth", AssetStatus.STOPPED))

            val result = ArchiveCategoryUseCase(repository, fixedAssetClock)("c1")

            assertEquals(CategoryActionResult.TrackedAssetsRemain(1), result)
            assertEquals(crypto, repository.get("c1"))
        }

    @Test
    fun archivingAGroupWithOnlyStoppedAssetsStampsIt() =
        runTest {
            val repository = repository(asset("eth", AssetStatus.STOPPED))

            val result = ArchiveCategoryUseCase(repository, fixedAssetClock)("c1")

            assertEquals(CategoryActionResult.Done, result)
            assertEquals(
                crypto.copy(status = AssetCategoryStatus.ARCHIVED, archivedAt = testNow, updatedAt = testNow),
                repository.get("c1"),
            )
        }

    @Test
    fun archivingADefaultGroupOrAMissingOneChangesNothing() =
        runTest {
            val repository = repository()
            val archive = ArchiveCategoryUseCase(repository, fixedAssetClock)

            assertEquals(CategoryActionResult.NotEditable, archive("gold"))
            assertEquals(CategoryActionResult.NotFound, archive("missing"))
            assertEquals(defaultCategory("gold"), repository.get("gold"))
        }

    @Test
    fun restoringBringsTheGroupBackAndClearsTheStamp() =
        runTest {
            val repository = repository()
            val restore = RestoreCategoryUseCase(repository, fixedAssetClock)

            assertEquals(CategoryActionResult.Done, restore("c2"))
            assertEquals(
                car.copy(status = AssetCategoryStatus.ACTIVE, archivedAt = null, updatedAt = testNow),
                repository.get("c2"),
            )
            assertEquals(CategoryActionResult.NotFound, restore("missing"))
        }

    @Test
    fun aGroupThatNeverHeldAnAssetIsDeleted() =
        runTest {
            val repository = repository()

            assertEquals(CategoryActionResult.Done, DeleteCategoryUseCase(repository)("c1"))
            assertNull(repository.get("c1"))
        }

    @Test
    fun aGroupWithAStoppedAssetIsKeptAndDefaultGroupsAreNeverDeleted() =
        runTest {
            val repository = repository(asset("eth", AssetStatus.STOPPED))
            val delete = DeleteCategoryUseCase(repository)

            assertEquals(CategoryActionResult.HasAssetHistory, delete("c1"))
            assertEquals(CategoryActionResult.NotEditable, delete("cash"))
            assertEquals(CategoryActionResult.NotFound, delete("missing"))
            assertEquals(crypto, repository.get("c1"))
        }
}

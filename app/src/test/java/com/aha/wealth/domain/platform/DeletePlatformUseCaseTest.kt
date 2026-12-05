package com.aha.wealth.domain.platform

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class DeletePlatformUseCaseTest {
    private fun useCase(
        repository: PlatformRepository,
        reader: PlatformUsageReader = FakePlatformUsageReader(),
    ) = DeletePlatformUseCase(repository, reader)

    @Test
    fun platformThatNeverHadAnAssetIsRemovedAndOthersStay() =
        runTest {
            val other = storedPlatform("v", "Vietcombank")
            val repository = InMemoryPlatformRepository(listOf(storedPlatform("m", "Ví MoMo"), other))

            val result = useCase(repository)("m")

            assertEquals(PlatformActionResult.Done, result)
            assertEquals(listOf(other), repository.all)
        }

    @Test
    fun archivedPlatformWithoutHistoryCanBeDeleted() =
        runTest {
            val repository =
                InMemoryPlatformRepository(listOf(storedPlatform("m", "Ví MoMo", PlatformStatus.ARCHIVED)))

            assertEquals(PlatformActionResult.Done, useCase(repository)("m"))
            assertEquals(emptyList<Platform>(), repository.all)
        }

    @Test
    fun assetHistoryBlocksDeletionAndKeepsTheRecord() =
        runTest {
            val before = storedPlatform("m", "Ví MoMo", PlatformStatus.ARCHIVED)
            val repository = InMemoryPlatformRepository(listOf(before))

            val result = useCase(repository, FakePlatformUsageReader(withAssetHistory = setOf("m")))("m")

            assertEquals(PlatformActionResult.HasAssetHistory, result)
            assertEquals(listOf(before), repository.all)
        }

    @Test
    fun trackedAssetsAlsoBlockDeletion() =
        runTest {
            val before = storedPlatform("m", "Ví MoMo")
            val repository = InMemoryPlatformRepository(listOf(before))

            val result = useCase(repository, FakePlatformUsageReader(activeAssets = mapOf("m" to 1)))("m")

            assertEquals(PlatformActionResult.HasAssetHistory, result)
            assertEquals(listOf(before), repository.all)
        }

    @Test
    fun missingPlatformIsNotFound() =
        runTest {
            assertEquals(PlatformActionResult.NotFound, useCase(InMemoryPlatformRepository())("gone"))
        }
}

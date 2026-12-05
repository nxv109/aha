package com.aha.wealth.domain.platform

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ArchivePlatformUseCaseTest {
    private fun useCase(
        repository: PlatformRepository,
        reader: PlatformUsageReader = FakePlatformUsageReader(),
    ) = ArchivePlatformUseCase(repository, reader, fixedLifecycleClock)

    @Test
    fun platformWithNoTrackedAssetIsArchivedAtTheClockTime() =
        runTest {
            val repository = InMemoryPlatformRepository(listOf(storedPlatform("m", "Ví MoMo")))

            val result = useCase(repository)("m")

            assertEquals(PlatformActionResult.Done, result)
            assertEquals(
                storedPlatform("m", "Ví MoMo").copy(
                    status = PlatformStatus.ARCHIVED,
                    archivedAt = LIFECYCLE_NOW,
                    updatedAt = LIFECYCLE_NOW,
                ),
                repository.all.single(),
            )
        }

    @Test
    fun trackedAssetsBlockArchivingWithTheirCountAndNothingChanges() =
        runTest {
            val before = storedPlatform("m", "Ví MoMo")
            val repository = InMemoryPlatformRepository(listOf(before))

            val result = useCase(repository, FakePlatformUsageReader(activeAssets = mapOf("m" to 3)))("m")

            assertEquals(PlatformActionResult.ActiveAssetsRemain(3), result)
            assertEquals(listOf(before), repository.all)
        }

    @Test
    fun onlyAssetHistoryDoesNotBlockArchiving() =
        runTest {
            val repository = InMemoryPlatformRepository(listOf(storedPlatform("m", "Ví MoMo")))

            val result = useCase(repository, FakePlatformUsageReader(withAssetHistory = setOf("m")))("m")

            assertEquals(PlatformActionResult.Done, result)
            assertEquals(PlatformStatus.ARCHIVED, repository.all.single().status)
        }

    @Test
    fun archivingAgainKeepsTheFirstArchiveTime() =
        runTest {
            val archived = storedPlatform("m", "Ví MoMo", PlatformStatus.ARCHIVED)
            val repository = InMemoryPlatformRepository(listOf(archived))

            assertEquals(PlatformActionResult.Done, useCase(repository)("m"))
            assertEquals(listOf(archived), repository.all)
        }

    @Test
    fun missingPlatformIsNotFound() =
        runTest {
            assertEquals(PlatformActionResult.NotFound, useCase(InMemoryPlatformRepository())("gone"))
        }
}

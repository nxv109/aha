package com.aha.wealth.domain.platform

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RestorePlatformUseCaseTest {
    private fun useCase(repository: PlatformRepository) = RestorePlatformUseCase(repository, fixedLifecycleClock)

    @Test
    fun archivedPlatformBecomesActiveWithNoArchiveTime() =
        runTest {
            val repository =
                InMemoryPlatformRepository(listOf(storedPlatform("m", "Ví MoMo", PlatformStatus.ARCHIVED)))

            val result = useCase(repository)("m")

            assertEquals(PlatformActionResult.Done, result)
            assertEquals(storedPlatform("m", "Ví MoMo").copy(updatedAt = LIFECYCLE_NOW), repository.all.single())
        }

    @Test
    fun restoringAnActivePlatformChangesNothing() =
        runTest {
            val active = storedPlatform("m", "Ví MoMo")
            val repository = InMemoryPlatformRepository(listOf(active))

            assertEquals(PlatformActionResult.Done, useCase(repository)("m"))
            assertEquals(listOf(active), repository.all)
        }

    @Test
    fun missingPlatformIsNotFound() =
        runTest {
            assertEquals(PlatformActionResult.NotFound, useCase(InMemoryPlatformRepository())("gone"))
        }
}

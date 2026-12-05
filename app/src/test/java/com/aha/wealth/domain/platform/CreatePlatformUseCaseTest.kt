package com.aha.wealth.domain.platform

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.IdGenerator
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CreatePlatformUseCaseTest {
    private val now = 1_764_900_000_000L
    private val fixedClock =
        object : Clock {
            override fun nowMillis() = now
        }
    private val fixedIds =
        object : IdGenerator {
            override fun newId() = "id-new"
        }

    private fun useCase(repository: PlatformRepository) = CreatePlatformUseCase(repository, fixedIds, fixedClock)

    private fun existing(
        id: String,
        name: String,
        status: PlatformStatus,
    ) = Platform(
        id = id,
        name = name,
        type = PlatformType.BANK,
        note = null,
        status = status,
        archivedAt = if (status == PlatformStatus.ARCHIVED) now - 1 else null,
        createdAt = now - 10,
        updatedAt = now - 10,
    )

    @Test
    fun createsActivePlatformWithNormalizedNameIdAndTimestamps() =
        runTest {
            val repository = InMemoryPlatformRepository()

            val result = useCase(repository)(PlatformInput("  Ví   MoMo ", PlatformType.E_WALLET, " Ví chính "))

            assertEquals(PlatformResult.Saved("id-new"), result)
            assertEquals(
                listOf(
                    Platform(
                        id = "id-new",
                        name = "Ví MoMo",
                        type = PlatformType.E_WALLET,
                        note = "Ví chính",
                        status = PlatformStatus.ACTIVE,
                        archivedAt = null,
                        createdAt = now,
                        updatedAt = now,
                    ),
                ),
                repository.all,
            )
        }

    @Test
    fun blankNoteIsStoredAsNull() =
        runTest {
            val repository = InMemoryPlatformRepository()

            useCase(repository)(PlatformInput("Vietcombank", PlatformType.BANK, "   \n "))

            assertNull(repository.all.single().note)
        }

    @Test
    fun noteIsOptional() =
        runTest {
            val repository = InMemoryPlatformRepository()

            val result = useCase(repository)(PlatformInput("Tiền mặt", PlatformType.CASH, null))

            assertEquals(PlatformResult.Saved("id-new"), result)
            assertNull(repository.all.single().note)
        }

    @Test
    fun invalidInputIsRejectedWithoutWriting() =
        runTest {
            val repository = InMemoryPlatformRepository()

            val result = useCase(repository)(PlatformInput("   ", PlatformType.BANK, null))

            assertEquals(PlatformResult.Invalid(PlatformError.NameEmpty), result)
            assertEquals(emptyList<Platform>(), repository.all)
        }

    @Test
    fun nameTakenByActivePlatform_isNameTakenAndWritesNothing() =
        runTest {
            val active = existing("id-1", "Vietcombank", PlatformStatus.ACTIVE)
            val repository = InMemoryPlatformRepository(listOf(active))

            val result = useCase(repository)(PlatformInput("  VIETCOMBANK ", PlatformType.BANK, null))

            assertEquals(PlatformResult.Invalid(PlatformError.NameTaken), result)
            assertEquals(listOf(active), repository.all)
        }

    @Test
    fun nameTakenByArchivedPlatform_pointsToItAndWritesNothing() =
        runTest {
            val archived = existing("id-9", "Ví MoMo", PlatformStatus.ARCHIVED)
            val repository = InMemoryPlatformRepository(listOf(archived))

            val result = useCase(repository)(PlatformInput("ví momo", PlatformType.E_WALLET, null))

            assertEquals(PlatformResult.Invalid(PlatformError.NameTakenByArchived("id-9", "Ví MoMo")), result)
            assertEquals(listOf(archived), repository.all)
        }
}

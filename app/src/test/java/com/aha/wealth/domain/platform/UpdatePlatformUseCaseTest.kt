package com.aha.wealth.domain.platform

import com.aha.wealth.core.common.Clock
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class UpdatePlatformUseCaseTest {
    private val now = 9_000L
    private val clock =
        object : Clock {
            override fun nowMillis() = now
        }

    private fun platform(
        id: String,
        name: String,
        status: PlatformStatus = PlatformStatus.ACTIVE,
        note: String? = null,
    ) = Platform(
        id = id,
        name = name,
        type = PlatformType.E_WALLET,
        note = note,
        status = status,
        archivedAt = if (status == PlatformStatus.ARCHIVED) 50L else null,
        createdAt = 10L,
        updatedAt = 20L,
    )

    private fun useCase(repository: PlatformRepository) = UpdatePlatformUseCase(repository, clock)

    @Test
    fun renamingToItsOwnNameInAnotherCaseIsSavedAndKeepsCreatedAt() =
        runTest {
            val repository = InMemoryPlatformRepository(listOf(platform("m", "Ví MoMo")))

            val result = useCase(repository)("m", PlatformInput("  VÍ   MOMO ", PlatformType.E_WALLET, null))

            assertEquals(PlatformResult.Saved("m"), result)
            assertEquals(platform("m", "VÍ MOMO").copy(updatedAt = now), repository.all.single())
        }

    @Test
    fun renamingToANameNobodyUsesIsSaved() =
        runTest {
            val repository = InMemoryPlatformRepository(listOf(platform("m", "Ví MoMo"), platform("v", "Vietcombank")))

            val result = useCase(repository)("m", PlatformInput("Ví chính", PlatformType.E_WALLET, null))

            assertEquals(PlatformResult.Saved("m"), result)
            assertEquals("Ví chính", repository.all.first { it.id == "m" }.name)
        }

    @Test
    fun typeAndNoteChangeWhileStatusAndArchivedAtStay() =
        runTest {
            val archived = platform("m", "Ví MoMo", PlatformStatus.ARCHIVED, note = "cũ")
            val repository = InMemoryPlatformRepository(listOf(archived))

            useCase(repository)("m", PlatformInput("Ví MoMo", PlatformType.OTHER, "  mới  "))

            assertEquals(
                archived.copy(type = PlatformType.OTHER, note = "mới", updatedAt = now),
                repository.all.single(),
            )
        }

    @Test
    fun blankNoteIsClearedToNull() =
        runTest {
            val repository = InMemoryPlatformRepository(listOf(platform("m", "Ví MoMo", note = "cũ")))

            useCase(repository)("m", PlatformInput("Ví MoMo", PlatformType.E_WALLET, "   "))

            assertEquals(null, repository.all.single().note)
        }

    @Test
    fun nameOfAnotherActivePlatformIsTakenAndNothingChanges() =
        runTest {
            val before = listOf(platform("m", "Ví MoMo"), platform("v", "Vietcombank"))
            val repository = InMemoryPlatformRepository(before)

            val result = useCase(repository)("m", PlatformInput("vietcombank", PlatformType.E_WALLET, null))

            assertEquals(PlatformResult.Invalid(PlatformError.NameTaken), result)
            assertEquals(before, repository.all)
        }

    @Test
    fun nameOfAnotherArchivedPlatformPointsToIt() =
        runTest {
            val before = listOf(platform("m", "Ví MoMo"), platform("z", "ZaloPay", PlatformStatus.ARCHIVED))
            val repository = InMemoryPlatformRepository(before)

            val result = useCase(repository)("m", PlatformInput("zalopay", PlatformType.E_WALLET, null))

            assertEquals(PlatformResult.Invalid(PlatformError.NameTakenByArchived("z", "ZaloPay")), result)
            assertEquals(before, repository.all)
        }

    @Test
    fun invalidInputIsRejectedWithoutWriting() =
        runTest {
            val before = listOf(platform("m", "Ví MoMo"))
            val repository = InMemoryPlatformRepository(before)

            val result = useCase(repository)("m", PlatformInput(" ", PlatformType.E_WALLET, null))

            assertEquals(PlatformResult.Invalid(PlatformError.NameEmpty), result)
            assertEquals(before, repository.all)
        }

    @Test
    fun missingPlatformIsNotFound() =
        runTest {
            val repository = InMemoryPlatformRepository()

            val result = useCase(repository)("gone", PlatformInput("Ví MoMo", PlatformType.E_WALLET, null))

            assertEquals(PlatformResult.Invalid(PlatformError.NotFound), result)
            assertEquals(emptyList<Platform>(), repository.all)
        }
}

package com.aha.wealth.domain.platform

import app.cash.turbine.test
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class ObservePlatformsUseCaseTest {
    private fun platform(
        id: String,
        name: String,
        status: PlatformStatus = PlatformStatus.ACTIVE,
    ) = Platform(
        id = id,
        name = name,
        type = PlatformType.BANK,
        note = null,
        status = status,
        archivedAt = if (status == PlatformStatus.ARCHIVED) 2L else null,
        createdAt = 1L,
        updatedAt = 1L,
    )

    private fun holdingsOf(map: Map<String, PlatformHoldings>) =
        object : PlatformUsageReader {
            override fun observeHoldings(): Flow<Map<String, PlatformHoldings>> = flowOf(map)
        }

    private fun useCase(
        repository: PlatformRepository,
        holdings: Map<String, PlatformHoldings> = emptyMap(),
    ) = ObservePlatformsUseCase(repository, holdingsOf(holdings))

    private fun List<PlatformListItem>.names() = map { it.platform.name }

    @Test
    fun activePlatformsAreSortedByVietnameseAlphabet() =
        runTest {
            val names = listOf("Đông", "Ân", "Dung", "Ăn", "An")
            val repository = InMemoryPlatformRepository(names.mapIndexed { i, name -> platform("id-$i", name) })

            val groups = useCase(repository)().first()

            assertEquals(listOf("An", "Ăn", "Ân", "Dung", "Đông"), groups.active.names())
        }

    @Test
    fun higherTotalComesFirstAndEqualTotalsFallBackToName() =
        runTest {
            val repository =
                InMemoryPlatformRepository(
                    listOf(platform("a", "An"), platform("z", "Zalo"), platform("b", "Ba")),
                )
            val holdings =
                mapOf(
                    "z" to PlatformHoldings(BigDecimal("1000000"), 1),
                    "b" to PlatformHoldings(BigDecimal("1000000.00"), 2),
                )

            val groups = useCase(repository, holdings)().first()

            assertEquals(listOf("Ba", "Zalo", "An"), groups.active.names())
        }

    @Test
    fun archivedPlatformsFormTheirOwnSortedGroup() =
        runTest {
            val repository =
                InMemoryPlatformRepository(
                    listOf(
                        platform("1", "Đông", PlatformStatus.ARCHIVED),
                        platform("2", "Vietcombank"),
                        platform("3", "Dung", PlatformStatus.ARCHIVED),
                    ),
                )

            val groups = useCase(repository)().first()

            assertEquals(listOf("Vietcombank"), groups.active.names())
            assertEquals(listOf("Dung", "Đông"), groups.archived.names())
        }

    @Test
    fun platformWithoutHoldingsShowsZeroValueAndNoAssets() =
        runTest {
            val repository = InMemoryPlatformRepository(listOf(platform("v", "Vietcombank"), platform("m", "MoMo")))
            val holdings = mapOf("m" to PlatformHoldings(BigDecimal("250000"), 3))

            val groups = useCase(repository, holdings)().first()

            assertEquals(
                listOf(
                    PlatformListItem(platform("m", "MoMo"), PlatformHoldings(BigDecimal("250000"), 3)),
                    PlatformListItem(platform("v", "Vietcombank"), PlatformHoldings(BigDecimal.ZERO, 0)),
                ),
                groups.active,
            )
        }

    @Test
    fun emitsAgainWhenPlatformsChange() =
        runTest {
            val repository = InMemoryPlatformRepository()

            useCase(repository)().test {
                assertEquals(PlatformGroups(emptyList(), emptyList()), awaitItem())

                repository.insert(platform("v", "Vietcombank"))

                assertEquals(listOf("Vietcombank"), awaitItem().active.names())
            }
        }
}

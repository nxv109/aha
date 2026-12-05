package com.aha.wealth.domain.platform

import app.cash.turbine.test
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class ObservePlatformDetailUseCaseTest {
    private val momo = Platform("m", "Ví MoMo", PlatformType.E_WALLET, "Ví phụ", PlatformStatus.ACTIVE, null, 1L, 1L)

    private fun holdingsOf(map: Map<String, PlatformHoldings>) =
        object : PlatformUsageReader {
            override fun observeHoldings(): Flow<Map<String, PlatformHoldings>> = flowOf(map)
        }

    @Test
    fun platformComesWithItsHoldings() =
        runTest {
            val holdings = PlatformHoldings(BigDecimal("1500000"), 2)
            val useCase =
                ObservePlatformDetailUseCase(
                    InMemoryPlatformRepository(listOf(momo)),
                    holdingsOf(
                        mapOf("m" to holdings),
                    ),
                )

            assertEquals(PlatformListItem(momo, holdings), useCase("m").first())
        }

    @Test
    fun platformWithoutHoldingsHasZeroValueAndNoAssets() =
        runTest {
            val useCase = ObservePlatformDetailUseCase(InMemoryPlatformRepository(listOf(momo)), holdingsOf(emptyMap()))

            assertEquals(PlatformListItem(momo, PlatformHoldings.NONE), useCase("m").first())
        }

    @Test
    fun followsEditsAndReportsNullOnceDeleted() =
        runTest {
            val repository = InMemoryPlatformRepository(listOf(momo))
            val useCase = ObservePlatformDetailUseCase(repository, holdingsOf(emptyMap()))

            useCase("m").test {
                assertEquals("Ví MoMo", awaitItem()?.platform?.name)

                repository.update(momo.copy(name = "VÍ MOMO"))
                assertEquals("VÍ MOMO", awaitItem()?.platform?.name)

                repository.delete("m")
                assertNull(awaitItem())
            }
        }
}

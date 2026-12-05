package com.aha.wealth.domain.platform

import app.cash.turbine.test
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class ObservePlatformDetailUseCaseTest {
    private val momo = Platform("m", "Ví MoMo", PlatformType.E_WALLET, "Ví phụ", PlatformStatus.ACTIVE, null, 1L, 1L)

    @Test
    fun platformComesWithItsHoldings() =
        runTest {
            val holdings = PlatformHoldings(BigDecimal("1500000"), 2)
            val useCase =
                ObservePlatformDetailUseCase(
                    InMemoryPlatformRepository(listOf(momo)),
                    FakePlatformUsageReader(holdings = mapOf("m" to holdings)),
                )

            assertEquals(PlatformListItem(momo, holdings), useCase("m").first()?.item)
        }

    @Test
    fun platformWithoutAssetsHasZeroValueAndCanBeArchivedOrDeleted() =
        runTest {
            val useCase =
                ObservePlatformDetailUseCase(InMemoryPlatformRepository(listOf(momo)), FakePlatformUsageReader())

            assertEquals(
                PlatformDetail(PlatformListItem(momo, PlatformHoldings.NONE), activeAssetCount = 0, canDelete = true),
                useCase("m").first(),
            )
        }

    @Test
    fun trackedAssetsAreCountedAndForbidDeleting() =
        runTest {
            val useCase =
                ObservePlatformDetailUseCase(
                    InMemoryPlatformRepository(listOf(momo)),
                    FakePlatformUsageReader(activeAssets = mapOf("m" to 3)),
                )

            val detail = useCase("m").first()

            assertEquals(3, detail?.activeAssetCount)
            assertEquals(false, detail?.canDelete)
        }

    @Test
    fun assetHistoryAloneForbidsDeleting() =
        runTest {
            val useCase =
                ObservePlatformDetailUseCase(
                    InMemoryPlatformRepository(listOf(momo)),
                    FakePlatformUsageReader(withAssetHistory = setOf("m")),
                )

            val detail = useCase("m").first()

            assertEquals(0, detail?.activeAssetCount)
            assertEquals(false, detail?.canDelete)
        }

    @Test
    fun followsEditsAndReportsNullOnceDeleted() =
        runTest {
            val repository = InMemoryPlatformRepository(listOf(momo))
            val useCase = ObservePlatformDetailUseCase(repository, FakePlatformUsageReader())

            useCase("m").test {
                assertEquals("Ví MoMo", awaitItem()?.item?.platform?.name)

                repository.update(momo.copy(name = "VÍ MOMO"))
                assertEquals("VÍ MOMO", awaitItem()?.item?.platform?.name)

                repository.delete("m")
                assertNull(awaitItem())
            }
        }
}

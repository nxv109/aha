package com.aha.wealth.domain.quickupdate

import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ObserveQuickUpdateRowsUseCaseTest {
    private val platforms =
        InMemoryPlatformRepository(
            listOf(testPlatform("vcb", "Vietcombank"), testPlatform("tcbs", "TCBS"), testPlatform("acb", "ACB")),
        )

    private suspend fun cardsOf(vararg rows: QuickUpdateRow): List<QuickUpdatePlatform> {
        val assets = InMemoryAssetRepository(rows.map { it.asset }, rows.map { it.current })
        return ObserveQuickUpdateRowsUseCase(assets, platforms)().first()
    }

    @Test
    fun trackedAssetsAreGroupedByPlatformLargestCardFirstAndLargestRowFirst() =
        runTest {
            val cards =
                cardsOf(
                    stockRow("fpt", platformId = "tcbs", quantity = "1000", price = "100000"),
                    stockRow("vnm", platformId = "tcbs", quantity = "1000", price = "200000"),
                    depositRow("sav", platformId = "vcb", value = "250000000"),
                )

            assertEquals(listOf("TCBS", "Vietcombank"), cards.map { it.name })
            assertEquals(listOf("tcbs", "vcb"), cards.map { it.platformId })
            assertEquals(listOf("vnm", "fpt"), cards[0].rows.map { it.asset.id })
            assertEquals("fpt-v", cards[0].rows[1].current.id)
        }

    @Test
    fun equalTotalsAndEqualValuesFollowTheVietnameseNameOrder() =
        runTest {
            val cards =
                cardsOf(
                    depositRow("b", platformId = "vcb", value = "100"),
                    depositRow("a", platformId = "vcb", value = "100"),
                    depositRow("c", platformId = "acb", value = "200"),
                )

            assertEquals(listOf("ACB", "Vietcombank"), cards.map { it.name })
            assertEquals(listOf("a", "b"), cards[1].rows.map { it.asset.id })
        }

    @Test
    fun stoppedAssetsAndPlatformsWithoutTrackedAssetsAreLeftOut() =
        runTest {
            val stopped = depositRow("old", platformId = "acb")
            val cards =
                cardsOf(
                    depositRow("sav", platformId = "vcb"),
                    stopped.copy(asset = stopped.asset.copy(status = AssetStatus.STOPPED)),
                )

            assertEquals(listOf("vcb"), cards.map { it.platformId })
            assertEquals(listOf("sav"), cards.single().rows.map { it.asset.id })
        }
}

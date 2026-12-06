package com.aha.wealth.domain.quickupdate

import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.DefaultAssetCategories
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.asset.testZone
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
        return ObserveQuickUpdateRowsUseCase(
            assets,
            platforms,
            InMemoryAssetCategoryRepository(DefaultAssetCategories.all),
            fixedAssetClock,
            testZone,
        )().first()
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

    @Test
    fun aRowOlderThanItsGroupsThresholdCarriesItsAge() =
        runTest {
            val bond =
                stockRow(
                    "bond",
                    date = testToday.minusDays(46),
                ).let { it.copy(asset = it.asset.copy(categoryId = "bond")) }
            val cards =
                cardsOf(
                    depositRow("old", date = testToday.minusDays(38)),
                    depositRow("new", date = testToday.minusDays(35)),
                    bond,
                )

            assertEquals(
                mapOf<String, Int?>("old" to 38, "new" to null, "bond" to null),
                cards.flatMap { it.rows }.associate { it.asset.id to it.staleDays },
            )
        }
}

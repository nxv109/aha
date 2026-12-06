package com.aha.wealth.domain.asset

import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class ObserveAssetsUseCaseTest {
    private val platforms = InMemoryPlatformRepository(listOf(testPlatform(), testPlatform("tcbs", "TCBS")))
    private val categories =
        InMemoryAssetCategoryRepository(DefaultAssetCategories.all + customCategory("crypto-id", "Tiền điện tử"))

    private fun asset(
        id: String,
        name: String,
        categoryId: String,
        platformId: String = "vcb",
        status: AssetStatus = AssetStatus.TRACKED,
    ) = storedAsset(id, name, platformId, status).copy(categoryId = categoryId)

    private fun valueOf(
        assetId: String,
        value: String,
    ) = Valuation(assetId + "-v", assetId, testToday, null, null, BigDecimal(value), "VND", ValuationSource.MANUAL, 1L)

    private suspend fun overviewOf(vararg rows: Pair<Asset, String>): AssetOverview {
        val repository =
            InMemoryAssetRepository(rows.map { it.first }, rows.map { (asset, value) -> valueOf(asset.id, value) })
        return ObserveAssetsUseCase(repository, platforms, categories)().first()
    }

    @Test
    fun trackedAssetsAreGroupedByCategoryLargestGroupFirstAndLargestAssetFirst() =
        runTest {
            val overview =
                overviewOf(
                    asset("fpt", "FPT", "stock", platformId = "tcbs") to "100",
                    asset("vnm", "VNM", "stock", platformId = "tcbs") to "300",
                    asset("sav", "Sổ tiết kiệm", "deposit") to "600",
                )

            assertEquals(listOf("deposit", "stock"), overview.groups.map { it.categoryId })
            assertEquals(listOf("VNM", "FPT"), overview.groups[1].items.map { it.asset.name })
            assertEquals(listOf("TCBS", "TCBS"), overview.groups[1].items.map { it.platformName })
            assertEquals(listOf(BigDecimal("600"), BigDecimal("400")), overview.groups.map { it.total })
            assertEquals(listOf(BigDecimal("60.0"), BigDecimal("40.0")), overview.groups.map { it.sharePercent })
            assertEquals(3, overview.trackedCount)
            assertEquals(BigDecimal("1000"), overview.total)
        }

    @Test
    fun onePlatformsAssetsComeAsOneListLargestFirstWithItsStoppedOnesApart() =
        runTest {
            val rows =
                listOf(
                    asset("fpt", "FPT", "stock", platformId = "tcbs") to "100",
                    asset("sav", "Sổ tiết kiệm", "deposit") to "600",
                    asset("gold", "Vàng", "gold") to "600",
                    asset("old", "Sổ cũ", "deposit", status = AssetStatus.STOPPED) to "50",
                    asset("cash", "Ăn trưa", "cash") to "10",
                )
            val repository =
                InMemoryAssetRepository(rows.map { it.first }, rows.map { (asset, value) -> valueOf(asset.id, value) })

            val overview = ObserveAssetsUseCase(repository, platforms, categories)("vcb").first()

            assertEquals(listOf("Sổ tiết kiệm", "Vàng", "Ăn trưa"), overview.tracked.map { it.asset.name })
            assertEquals(listOf("old"), overview.stopped.map { it.asset.id })
            assertEquals(BigDecimal("1210"), overview.total)
        }

    @Test
    fun equalValuesFallBackToVietnameseNameOrderAndEqualGroupsToTheFixedGroupOrder() =
        runTest {
            val overview =
                overviewOf(
                    asset("b", "Ăn", "gold") to "5",
                    asset("a", "An", "gold") to "5",
                    asset("c", "Đông", "cash") to "10",
                )

            assertEquals(listOf("cash", "gold"), overview.groups.map { it.categoryId })
            assertEquals(listOf("An", "Ăn"), overview.groups[1].items.map { it.asset.name })
        }

    @Test
    fun sharesAreRoundedHalfUpToOneDecimal() =
        runTest {
            val overview =
                overviewOf(
                    asset("a", "A", "cash") to "1",
                    asset("b", "B", "gold") to "1",
                    asset("c", "C", "stock") to "1",
                )

            assertEquals(List(3) { BigDecimal("33.3") }, overview.groups.map { it.sharePercent })
        }

    @Test
    fun stoppedAssetsAreListedApartAndLeftOutOfEveryTotal() =
        runTest {
            val overview =
                overviewOf(
                    asset("a", "Sổ cũ", "deposit", status = AssetStatus.STOPPED) to "900",
                    asset("b", "Ví", "cash") to "100",
                )

            assertEquals(listOf("Sổ cũ"), overview.stopped.map { it.asset.name })
            assertEquals(listOf("cash"), overview.groups.map { it.categoryId })
            assertEquals(BigDecimal("100.0"), overview.groups.single().sharePercent)
            assertEquals(1, overview.trackedCount)
            assertEquals(BigDecimal("100"), overview.total)
        }

    @Test
    fun onlyStoppedAssetsMeansNoSharesAndTheListIsNotEmpty() =
        runTest {
            val overview = overviewOf(asset("a", "Sổ cũ", "deposit", status = AssetStatus.STOPPED) to "900")

            assertEquals(emptyList<AssetGroup>(), overview.groups)
            assertEquals(BigDecimal.ZERO, overview.total)
            assertEquals(false, overview.isEmpty)
        }

    @Test
    fun noAssetsAtAllIsEmpty() =
        runTest {
            val overview = overviewOf()

            assertTrue(overview.isEmpty)
            assertNull(overview.groups.firstOrNull())
        }

    @Test
    fun aZeroTotalShowsNoShare() =
        runTest {
            val overview = overviewOf(asset("a", "Ví trống", "cash") to "0")

            assertNull(overview.groups.single().sharePercent)
        }

    @Test
    fun aCustomGroupCarriesItsNameAndFollowsTheDefaultGroupsWhenTotalsTie() =
        runTest {
            val overview =
                overviewOf(
                    asset("btc", "Bitcoin", "crypto-id") to "500",
                    asset("sav", "Sổ tiết kiệm", "other") to "500",
                    asset("fpt", "FPT", "stock") to "900",
                )

            assertEquals(listOf("stock", "other", "crypto-id"), overview.groups.map { it.categoryId })
            assertEquals(
                "Tiền điện tử",
                overview.groups
                    .last()
                    .category.name,
            )
            assertEquals(
                false,
                overview.groups
                    .last()
                    .category.isDefault,
            )
        }

    @Test
    fun anAssetWhoseGroupHasNoRowStillCountsAndItsGroupSortsLast() =
        runTest {
            val overview =
                overviewOf(
                    asset("x", "Lạ", "gone") to "100",
                    asset("sav", "Sổ", "deposit") to "100",
                )

            assertEquals(listOf("deposit", "gone"), overview.groups.map { it.categoryId })
            assertEquals(BigDecimal("200"), overview.total)
        }
}

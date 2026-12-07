package com.aha.wealth.domain.asset

import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.domain.transaction.AssetTransaction
import com.aha.wealth.domain.transaction.InMemoryTransactionRepository
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.domain.transaction.testTransaction
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class ObserveAssetDetailUseCaseTest {
    private val platforms = InMemoryPlatformRepository(listOf(testPlatform("tcbs", "TCBS")))

    private fun valuation(
        id: String,
        daysAgo: Long,
        quantity: String?,
        value: String,
        createdAt: Long = 1L,
    ) = Valuation(
        id = id,
        assetId = "fpt",
        valuationDate = testToday.minusDays(daysAgo),
        quantity = quantity?.let(::BigDecimal),
        unitPrice = null,
        value = BigDecimal(value),
        currency = "VND",
        source = ValuationSource.MANUAL,
        createdAt = createdAt,
    )

    private val categories =
        InMemoryAssetCategoryRepository(DefaultAssetCategories.all + customCategory("c1", "Bảo hiểm"))

    private val fpt = storedAsset("fpt", "FPT", platformId = "tcbs").copy(costBasis = BigDecimal("72000000"))

    private suspend fun detailOf(
        asset: Asset,
        vararg valuations: Valuation,
        transactions: List<AssetTransaction> = emptyList(),
    ): AssetDetail? {
        val assets = InMemoryAssetRepository(listOf(asset), valuations.toList())
        return ObserveAssetDetailUseCase(
            assets,
            platforms,
            categories,
            InMemoryTransactionRepository(assets, transactions),
            fixedAssetClock,
            testZone,
        )("fpt").first()
    }

    @Test
    fun theDetailKnowsWhetherTheAssetHasATransactionAsSourceOrTarget() =
        runTest {
            val one = valuation("a", 0, "1000", "85000000")
            val asTarget = testTransaction(TransactionType.TRANSFER, "1", assetId = "cash", counterAssetId = "fpt")

            assertEquals(false, detailOf(fpt, one)!!.hasTransactions)
            assertEquals(true, detailOf(fpt, one, transactions = listOf(asTarget))!!.hasTransactions)
            assertEquals(false, detailOf(fpt, one, transactions = listOf(asTarget))!!.canDelete)
        }

    @Test
    fun theDetailCarriesThePlatformNameAndEveryValuationNewestFirst() =
        runTest {
            val detail =
                detailOf(
                    fpt,
                    valuation("old", 30, "1000", "80000000"),
                    valuation("today-first", 0, "1000", "84000000", createdAt = 1L),
                    valuation("today-last", 0, "1000", "85000000", createdAt = 2L),
                )!!

            assertEquals("TCBS", detail.platformName)
            assertEquals("today-last", detail.current.id)
            assertEquals(listOf("today-last", "today-first", "old"), detail.valuations.map { it.id })
        }

    @Test
    fun theAverageCostIsTheCostBasisOverTheCurrentQuantityRoundedToWholeDong() =
        runTest {
            val detail = detailOf(fpt, valuation("v", 0, "3", "255000"))!!

            assertEquals(BigDecimal("24000000"), detail.averageCost)
        }

    @Test
    fun thereIsNoAverageCostWithoutACostBasisOrAQuantity() =
        runTest {
            assertNull(detailOf(fpt.copy(costBasis = null), valuation("v", 0, "3", "255000"))!!.averageCost)
            assertNull(detailOf(fpt, valuation("v", 0, null, "255000"))!!.averageCost)
        }

    @Test
    fun anUnknownAssetGivesNoDetail() =
        runTest {
            val assets = InMemoryAssetRepository()
            assertNull(
                ObserveAssetDetailUseCase(
                    assets,
                    platforms,
                    categories,
                    InMemoryTransactionRepository(assets),
                    fixedAssetClock,
                    testZone,
                )("fpt").first(),
            )
        }

    @Test
    fun theDetailCarriesTheAssetsGroupDefaultOrCustom() =
        runTest {
            assertEquals(defaultCategory("stock"), detailOf(fpt, valuation("a", 0, "1000", "85000000"))?.category)
            assertEquals(
                "Bảo hiểm",
                detailOf(fpt.copy(categoryId = "c1"), valuation("a", 0, "1000", "85000000"))?.category?.name,
            )
            val orphan = detailOf(fpt.copy(categoryId = "gone"), valuation("a", 0, "1000", "85000000"))
            assertEquals(Int.MAX_VALUE, orphan?.category?.sortOrder)
        }

    @Test
    fun anAssetOfAnArchivedGroupStillNamesItsGroup() =
        runTest {
            val stoppedBtc = fpt.copy(id = "fpt", categoryId = "c2", status = AssetStatus.STOPPED)
            val assets = InMemoryAssetRepository(listOf(stoppedBtc), listOf(valuation("a", 0, "1000", "85000000")))
            val detail =
                ObserveAssetDetailUseCase(
                    assets,
                    platforms,
                    InMemoryAssetCategoryRepository(
                        DefaultAssetCategories.all +
                            customCategory("c2", "Crypto", status = AssetCategoryStatus.ARCHIVED),
                    ),
                    InMemoryTransactionRepository(assets),
                    fixedAssetClock,
                    testZone,
                )("fpt").first()

            assertEquals("Crypto" to AssetCategoryStatus.ARCHIVED, detail?.category?.name to detail?.category?.status)
        }

    @Test
    fun aTrackedAssetOlderThanItsGroupsThresholdCarriesItsAge() =
        runTest {
            assertEquals(38, detailOf(fpt, valuation("a", 38, "1000", "85000000"))?.staleDays)
            assertNull(detailOf(fpt, valuation("a", 35, "1000", "85000000"))?.staleDays)
        }

    @Test
    fun aStoppedAssetIsNeverStale() =
        runTest {
            val stopped = fpt.copy(status = AssetStatus.STOPPED, stoppedAt = 9L)

            assertNull(detailOf(stopped, valuation("a", 38, "1000", "85000000"))?.staleDays)
        }
}

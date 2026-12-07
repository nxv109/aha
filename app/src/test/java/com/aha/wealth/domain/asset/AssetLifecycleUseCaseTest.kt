package com.aha.wealth.domain.asset

import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.transaction.InMemoryTransactionRepository
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.domain.transaction.testTransaction
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

/** A5 stop tracking, A6 reopen, A7 delete. */
class AssetLifecycleUseCaseTest {
    private val platforms =
        InMemoryPlatformRepository(listOf(testPlatform(), testPlatform("old", "Ngân hàng cũ", PlatformStatus.ARCHIVED)))

    private val fpt = storedAsset("fpt", "FPT")

    private fun valuation(
        id: String,
        assetId: String = "fpt",
    ) = Valuation(
        id,
        assetId,
        testToday,
        BigDecimal("1000"),
        BigDecimal("85000"),
        BigDecimal("85000000"),
        Currencies.VND,
        ValuationSource.MANUAL,
        1L,
    )

    private fun repository(
        vararg assets: Asset,
        valuations: List<Valuation> = assets.map { valuation("v-${it.id}", it.id) },
    ) = InMemoryAssetRepository(assets.toList(), valuations)

    private fun stop(assets: AssetRepository) = StopTrackingAssetUseCase(assets, fixedAssetClock)

    private val crypto = customCategory("c1", "Crypto", ValuationMethod.QUANTITY_PRICE)
    private val archivedCrypto = crypto.copy(status = AssetCategoryStatus.ARCHIVED, archivedAt = 1L)

    private fun reopen(
        assets: AssetRepository,
        categories: AssetCategoryRepository = InMemoryAssetCategoryRepository(),
    ) = ReopenAssetUseCase(assets, platforms, categories, fixedAssetClock)

    @Test
    fun stoppingMarksTheAssetStoppedTodayAndKeepsItsValuations() =
        runTest {
            val assets = repository(fpt)
            val before = assets.valuations

            assertEquals(AssetActionResult.Done, stop(assets)("fpt"))

            assertEquals(
                fpt.copy(status = AssetStatus.STOPPED, stoppedAt = testNow, updatedAt = testNow),
                assets.assets.single(),
            )
            assertEquals(before, assets.valuations)
        }

    @Test
    fun stoppingAStoppedAssetChangesNothing() =
        runTest {
            val stopped = storedAsset("fpt", "FPT", status = AssetStatus.STOPPED)
            val assets = repository(stopped)

            assertEquals(AssetActionResult.Done, stop(assets)("fpt"))
            assertEquals(stopped, assets.assets.single())
            assertEquals(AssetActionResult.NotFound, stop(assets)("gone"))
        }

    @Test
    fun reopeningTracksTheAssetAgain() =
        runTest {
            val assets = repository(storedAsset("fpt", "FPT", status = AssetStatus.STOPPED))

            assertEquals(AssetActionResult.Done, reopen(assets)("fpt"))

            assertEquals(fpt.copy(updatedAt = testNow), assets.assets.single())
        }

    @Test
    fun reopeningIsRefusedWhileThePlatformIsArchived() =
        runTest {
            val stopped = storedAsset("fpt", "FPT", platformId = "old", status = AssetStatus.STOPPED)
            val assets = repository(stopped)

            assertEquals(AssetActionResult.PlatformArchived("Ngân hàng cũ"), reopen(assets)("fpt"))
            assertEquals(stopped, assets.assets.single())
        }

    @Test
    fun reopeningIsRefusedWhenATrackedAssetOnThePlatformHasTheSameName() =
        runTest {
            val stopped = storedAsset("old-fpt", "fpt", status = AssetStatus.STOPPED)
            val assets = repository(fpt, stopped)

            assertEquals(AssetActionResult.NameTaken, reopen(assets)("old-fpt"))
            assertEquals(AssetStatus.STOPPED, assets.assets.last().status)
        }

    @Test
    fun reopeningATrackedOrMissingAsset() =
        runTest {
            val assets = repository(fpt)

            assertEquals(AssetActionResult.Done, reopen(assets)("fpt"))
            assertEquals(fpt, assets.assets.single())
            assertEquals(AssetActionResult.NotFound, reopen(assets)("gone"))
        }

    @Test
    fun anAssetWithOneValuationIsDeletedWithIt() =
        runTest {
            val assets = repository(fpt, storedAsset("vnm", "VNM"))

            assertEquals(
                AssetActionResult.Done,
                DeleteAssetUseCase(assets, InMemoryTransactionRepository(assets))("fpt"),
            )

            assertEquals(listOf("vnm"), assets.assets.map { it.id })
            assertEquals(listOf("v-vnm"), assets.valuations.map { it.id })
        }

    @Test
    fun anAssetWithTwoValuationsIsNotDeleted() =
        runTest {
            val assets = repository(fpt, valuations = listOf(valuation("a"), valuation("b")))

            assertEquals(
                AssetActionResult.HasHistory,
                DeleteAssetUseCase(assets, InMemoryTransactionRepository(assets))("fpt"),
            )
            assertEquals(listOf(fpt), assets.assets)
            assertEquals(
                AssetActionResult.NotFound,
                DeleteAssetUseCase(assets, InMemoryTransactionRepository(assets))("gone"),
            )
        }

    @Test
    fun onlyAnAssetWithASingleValuationCanBeDeleted() {
        val detail = { count: Int ->
            AssetDetail(
                fpt,
                valuation("a"),
                "Vietcombank",
                List(count) { valuation("v$it") },
                null,
                defaultCategory("stock"),
            )
        }

        assertEquals(true, detail(1).canDelete)
        assertEquals(false, detail(2).canDelete)
        assertEquals(false, detail(1).copy(hasTransactions = true).canDelete)
    }

    @Test
    fun anAssetWithATransactionAsSourceOrTargetIsNotDeleted() =
        runTest {
            val fund = storedAsset("fund-b", "Quỹ mở B")
            val assets =
                InMemoryAssetRepository(
                    listOf(fpt, fund),
                    listOf(valuation("a"), valuation("b").copy(assetId = "fund-b")),
                )
            val transfer = testTransaction(TransactionType.TRANSFER, "10000000", counterAssetId = "fund-b")
            val delete = DeleteAssetUseCase(assets, InMemoryTransactionRepository(assets, listOf(transfer)))

            assertEquals(AssetActionResult.HasHistory, delete("fpt"))
            assertEquals(AssetActionResult.HasHistory, delete("fund-b"))
            assertEquals(listOf(fpt, fund), assets.assets)
        }

    @Test
    fun reopeningIsRefusedWhileTheGroupIsArchived() =
        runTest {
            val btc = storedAsset("btc", "Bitcoin", status = AssetStatus.STOPPED).copy(categoryId = "c1")
            val assets = repository(btc)

            val result = reopen(assets, InMemoryAssetCategoryRepository(listOf(archivedCrypto)))("btc")

            assertEquals(AssetActionResult.CategoryArchived("Crypto"), result)
            assertEquals(AssetStatus.STOPPED, assets.assets.single().status)
        }

    @Test
    fun anArchivedPlatformIsReportedBeforeAnArchivedGroupAndTheGroupBeforeATakenName() =
        runTest {
            val categories = InMemoryAssetCategoryRepository(listOf(archivedCrypto))
            val onOld =
                storedAsset("btc", "Bitcoin", platformId = "old", status = AssetStatus.STOPPED).copy(categoryId = "c1")
            val stopped = storedAsset("btc2", "Bitcoin", status = AssetStatus.STOPPED).copy(categoryId = "c1")
            val tracked = storedAsset("btc3", "Bitcoin").copy(categoryId = "c1")

            assertEquals(
                AssetActionResult.PlatformArchived("Ngân hàng cũ"),
                reopen(repository(onOld), categories)("btc"),
            )
            assertEquals(
                AssetActionResult.CategoryArchived("Crypto"),
                reopen(repository(stopped, tracked), categories)("btc2"),
            )
        }
}

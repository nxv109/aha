package com.aha.wealth.domain.dashboard

import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.DefaultAssetCategories
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.ObserveAssetsUseCase
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.testNow
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.dashboard.DashboardSample.day
import com.aha.wealth.domain.dashboard.DashboardSample.valuation
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.domain.quickupdate.InMemoryQuickUpdateRepository
import com.aha.wealth.domain.quickupdate.QuickUpdate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant

/** D7 of F-007: the change of the total since the day before the latest quick update. */
class TotalChangeTest {
    private val dec4Millis = Instant.parse("2026-12-04T03:00:00Z").toEpochMilli()

    private suspend fun TestScope.changeOf(
        assets: List<Asset> = DashboardSample.assets,
        valuations: List<Valuation> = DashboardSample.valuations,
        quickUpdates: List<QuickUpdate> = listOf(QuickUpdate("q1", day(5), 1L, 1, 0)),
    ): TotalChange? {
        val assetRepository = InMemoryAssetRepository(assets, valuations)
        val quickUpdateRepository = InMemoryQuickUpdateRepository(assetRepository)
        quickUpdates.forEach { quickUpdateRepository.save(it, emptyList(), emptyList()) }
        val platforms = InMemoryPlatformRepository(DashboardSample.platforms)
        val useCase =
            ObserveDashboardUseCase(
                ObserveAssetsUseCase(
                    assetRepository,
                    platforms,
                    InMemoryAssetCategoryRepository(DefaultAssetCategories.all),
                    fixedAssetClock,
                    testZone,
                ),
                platforms,
                ObserveChangeBaselineUseCase(quickUpdateRepository, assetRepository, testZone),
                StandardTestDispatcher(testScheduler),
            )
        return useCase().first().change
    }

    private fun Asset.stoppedOn(millis: Long) = DashboardSample.stopped(this, millis)

    @Test
    fun theSampleRoseByFiveMillionSinceTheDayBeforeItsQuickUpdate() =
        runTest {
            assertEquals(TotalChange(BigDecimal("5000000"), BigDecimal("1.6"), day(5)), changeOf())
        }

    @Test
    fun noQuickUpdateYetHasNoChange() =
        runTest {
            assertNull(changeOf(quickUpdates = emptyList()))
        }

    @Test
    fun anAssetStoppedAfterTheDayStillCountsThenAndTheTotalFalls() =
        runTest {
            val assets = DashboardSample.assets.map { if (it.id == "fpt") it.stoppedOn(testNow) else it }

            assertEquals(TotalChange(BigDecimal("-80000000"), BigDecimal("-25.8"), day(5)), changeOf(assets))
        }

    @Test
    fun anAssetStoppedByTheDayNoLongerCountsThen() =
        runTest {
            val assets = DashboardSample.assets.map { if (it.id == "gold") it.stoppedOn(dec4Millis) else it }

            // Then: 200 + 80 + 15 = 295 million; now: 200 + 85 + 15 = 300 million.
            assertEquals(TotalChange(BigDecimal("5000000"), BigDecimal("1.7"), day(5)), changeOf(assets))
        }

    @Test
    fun anAssetWithNoValuationByTheDayIsNotPartOfThatTotal() =
        runTest {
            val btc = DashboardSample.etf.copy(id = "btc", name = "BTC", categoryId = "other")

            val change =
                changeOf(
                    DashboardSample.assets + btc,
                    DashboardSample.valuations + valuation("btc-1", "btc", day(5), "35000000"),
                )

            assertEquals(TotalChange(BigDecimal("40000000"), BigDecimal("12.9"), day(5)), change)
        }

    @Test
    fun aTotalOfZeroThenHasNoPercent() =
        runTest {
            val change =
                changeOf(
                    listOf(DashboardSample.saving),
                    listOf(valuation("s1", "sav", day(1), "0"), valuation("s2", "sav", day(5), "100")),
                )

            assertEquals(TotalChange(BigDecimal("100"), null, day(5)), change)
        }

    @Test
    fun noAssetCountedByTheDayHasNoChange() =
        runTest {
            assertNull(changeOf(listOf(DashboardSample.saving), listOf(valuation("s1", "sav", day(5), "100"))))
        }

    @Test
    fun nothingMovedIsAChangeOfZero() =
        runTest {
            val change = changeOf(valuations = DashboardSample.valuations - DashboardSample.fptNow)

            assertEquals(0, change!!.amount.signum())
            assertEquals(BigDecimal("0.0"), change.percent)
        }

    @Test
    fun theLatestQuickUpdateIsTheOneOfTheNewestDay() =
        runTest {
            val change =
                changeOf(
                    quickUpdates = listOf(QuickUpdate("q1", day(5), 1L, 1, 0), QuickUpdate("q0", day(2), 9L, 1, 0)),
                )

            assertEquals(day(5), change?.quickUpdateDate)
        }
}

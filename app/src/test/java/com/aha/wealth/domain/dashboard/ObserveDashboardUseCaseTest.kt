package com.aha.wealth.domain.dashboard

import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.DefaultAssetCategories
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.ObserveAssetsUseCase
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.customCategory
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.dashboard.DashboardSample.day
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.domain.platform.Platform
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
import com.aha.wealth.domain.quickupdate.InMemoryQuickUpdateRepository
import com.aha.wealth.domain.stale.StaleSummary
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class ObserveDashboardUseCaseTest {
    private val categories =
        InMemoryAssetCategoryRepository(DefaultAssetCategories.all + customCategory("crypto", "Tiền điện tử"))

    private suspend fun TestScope.dashboardOf(
        assets: List<Asset> = DashboardSample.assets,
        valuations: List<Valuation> = DashboardSample.valuations,
        platforms: List<Platform> = DashboardSample.platforms,
    ): Dashboard {
        val assetRepository = InMemoryAssetRepository(assets, valuations)
        val platformRepository = InMemoryPlatformRepository(platforms)
        val useCase =
            ObserveDashboardUseCase(
                ObserveAssetsUseCase(assetRepository, platformRepository, categories, fixedAssetClock, testZone),
                platformRepository,
                ObserveChangeBaselineUseCase(InMemoryQuickUpdateRepository(assetRepository), assetRepository, testZone),
                StandardTestDispatcher(testScheduler),
            )
        return useCase().first()
    }

    @Test
    fun theSampleAddsUpToItsTotalLatestDateAndGroupSharesLargestFirst() =
        runTest {
            val dashboard = dashboardOf()

            assertEquals(BigDecimal("315000000"), dashboard.total)
            assertEquals(day(5), dashboard.lastValuationDate)
            assertEquals(listOf("deposit", "stock", "gold", "etf"), dashboard.byCategory.map { it.categoryId })
            assertEquals(
                listOf("63.5", "27.0", "4.8", "4.8").map(::BigDecimal),
                dashboard.byCategory.map { it.sharePercent },
            )
            assertEquals(listOf(1, 1, 1, 1), dashboard.byCategory.map { it.items.size })
            assertFalse(dashboard.isEmpty)
        }

    @Test
    fun platformsComeLargestFirstWithTheirGroupsAndShare() =
        runTest {
            val platforms = dashboardOf().byPlatform

            assertEquals(listOf("Vietcombank", "TCBS", "Két nhà"), platforms.map { it.platform.name })
            assertEquals(listOf("63.5", "31.7", "4.8").map(::BigDecimal), platforms.map { it.sharePercent })
            val tcbs = platforms[1].holdings
            assertEquals(BigDecimal("100000000"), tcbs.totalValue)
            assertEquals(2, tcbs.assetCount)
            assertEquals(listOf("stock", "etf"), tcbs.categories.map { it.id })
        }

    @Test
    fun aStoppedAssetLeavesTheTotalTheDateItsGroupAndItsPlatform() =
        runTest {
            val assets = DashboardSample.assets.map { if (it.id == "fpt") DashboardSample.stopped(it, 1L) else it }

            val dashboard = dashboardOf(assets)

            assertEquals(BigDecimal("230000000"), dashboard.total)
            assertEquals(day(3), dashboard.lastValuationDate)
            assertEquals(listOf("deposit", "gold", "etf"), dashboard.byCategory.map { it.categoryId })
            val tcbs = dashboard.byPlatform.single { it.platform.id == "tcbs" }.holdings
            assertEquals(BigDecimal("15000000"), tcbs.totalValue)
            assertEquals(listOf("etf"), tcbs.categories.map { it.id })
        }

    @Test
    fun aCustomGroupWithATrackedAssetHasItsOwnShare() =
        runTest {
            val btc = DashboardSample.etf.copy(id = "btc", name = "BTC", categoryId = "crypto")

            val dashboard =
                dashboardOf(
                    DashboardSample.assets + btc,
                    DashboardSample.valuations + DashboardSample.valuation("btc-1", "btc", day(4), "35000000"),
                )

            assertEquals("crypto", dashboard.byCategory[2].categoryId)
            assertEquals("Tiền điện tử", dashboard.byCategory[2].category.name)
            assertEquals(BigDecimal("10.0"), dashboard.byCategory[2].sharePercent)
        }

    @Test
    fun platformsOfEqualValueFollowVietnameseNameOrder() =
        runTest {
            val acb = Platform("acb", "ACB", PlatformType.BANK, null, PlatformStatus.ACTIVE, null, 1L, 1L)
            val dong = Platform("dong", "Đông Á", PlatformType.BANK, null, PlatformStatus.ACTIVE, null, 1L, 1L)
            val one = DashboardSample.saving.copy(id = "one", platformId = "dong")
            val two = DashboardSample.saving.copy(id = "two", platformId = "acb")

            val dashboard =
                dashboardOf(
                    listOf(one, two),
                    listOf(
                        DashboardSample.valuation("one-1", "one", day(1), "10"),
                        DashboardSample.valuation("two-1", "two", day(1), "10"),
                    ),
                    listOf(dong, acb),
                )

            assertEquals(listOf("ACB", "Đông Á"), dashboard.byPlatform.map { it.platform.name })
        }

    @Test
    fun anAssetWhosePlatformIsNotListedStillCountsButHasNoPlatformRow() =
        runTest {
            val dashboard = dashboardOf(platforms = listOf(DashboardSample.vcb, DashboardSample.tcbs))

            assertEquals(BigDecimal("315000000"), dashboard.total)
            assertEquals(listOf("vcb", "tcbs"), dashboard.byPlatform.map { it.platform.id })
        }

    @Test
    fun noAssetIsEmptyWithNoDateAndOnlyStoppedAssetsSaySo() =
        runTest {
            val none = dashboardOf(emptyList(), emptyList())
            val stoppedOnly = dashboardOf(listOf(DashboardSample.stopped(DashboardSample.saving, 1L)))

            assertTrue(none.isEmpty)
            assertFalse(none.hasStoppedOnly)
            assertNull(none.lastValuationDate)
            assertEquals(BigDecimal.ZERO, none.total)
            assertTrue(stoppedOnly.isEmpty)
            assertTrue(stoppedOnly.hasStoppedOnly)
            assertTrue(stoppedOnly.byPlatform.isEmpty())
        }

    @Test
    fun theF008SampleHasOneStaleAssetWorthItsShareOfTheTotal() =
        runTest {
            val fund = DashboardSample.saving.copy(id = "fundD", name = "Quỹ trái phiếu D", categoryId = "fund")
            val bond = DashboardSample.saving.copy(id = "bondE", name = "Trái phiếu E", categoryId = "bond")
            val dashboard =
                dashboardOf(
                    assets = listOf(DashboardSample.saving, fund, bond, DashboardSample.fpt),
                    valuations =
                        listOf(
                            DashboardSample.valuation("sav-1", "sav", day(1), "200000000"),
                            DashboardSample.valuation("fundD-1", "fundD", LocalDate.of(2026, 10, 28), "60000000"),
                            DashboardSample.valuation("bondE-1", "bondE", LocalDate.of(2026, 10, 20), "75000000"),
                            DashboardSample.valuation("fpt-1", "fpt", day(5), "85000000", "1000", "85000"),
                        ),
                )

            assertEquals(StaleSummary(1, BigDecimal("60000000"), BigDecimal("14.3")), dashboard.stale)
        }

    @Test
    fun noStaleAssetHasNoSummary() =
        runTest {
            assertNull(dashboardOf().stale)
        }
}

package com.aha.wealth.domain.goal

import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.DefaultAssetCategories
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.ObserveAssetsUseCase
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.dashboard.DashboardSample
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.domain.platform.Platform
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
import java.time.LocalDate

/**
 * The sample of the F-011 spec's Success Criteria: Sổ tiết kiệm A 200.000.000 ₫, Quỹ mở B 50.000.000 ₫,
 * FPT 85.000.000 ₫ (total 335.000.000 ₫); "Quỹ khẩn cấp" (200.000.000 ₫, 06/2027) holds 60% of A and all of B.
 */
object GoalSample {
    val fmarket = Platform("fmarket", "Fmarket", PlatformType.FUND, null, PlatformStatus.ACTIVE, null, 1L, 1L)
    val platforms = DashboardSample.platforms + fmarket

    val deposit = DashboardSample.saving.copy(id = "deposit", name = "Sổ tiết kiệm A")
    val fund = DashboardSample.etf.copy(id = "fund", name = "Quỹ mở B", categoryId = "fund", platformId = "fmarket")
    val fpt = DashboardSample.fpt
    val assets = listOf(deposit, fund, fpt)

    private val firstOfDecember: LocalDate = LocalDate.of(2026, 12, 1)
    val valuations =
        listOf(
            DashboardSample.valuation("deposit-1", "deposit", firstOfDecember, "200000000"),
            DashboardSample.valuation("fund-1", "fund", firstOfDecember, "50000000"),
            DashboardSample.valuation("fpt-1", "fpt", firstOfDecember, "85000000", "1000", "85000"),
        )

    val emergency = storedGoal()
    val emergencyAllocations =
        listOf(GoalAllocation("emergency", "deposit", 60), GoalAllocation("emergency", "fund", 100))

    fun assetRepository() = InMemoryAssetRepository(assets, valuations)

    fun observeAssets(repository: InMemoryAssetRepository = assetRepository()) =
        ObserveAssetsUseCase(
            repository,
            InMemoryPlatformRepository(platforms),
            InMemoryAssetCategoryRepository(DefaultAssetCategories.all),
            fixedAssetClock,
            testZone,
        )

    fun stopFund(repository: InMemoryAssetRepository) =
        kotlinx.coroutines.runBlocking { repository.update(fund.copy(status = AssetStatus.STOPPED, stoppedAt = 2L)) }
}

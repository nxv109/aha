package com.aha.wealth.presentation.goal

import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.storedAsset
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.goal.GoalAllocation
import com.aha.wealth.domain.goal.GoalRepository
import com.aha.wealth.domain.goal.storedGoal
import com.aha.wealth.domain.platform.PlatformRepository
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

/**
 * The F-011 spec's sample on the real database: Sổ tiết kiệm A 200.000.000 ₫, Quỹ mở B 50.000.000 ₫, FPT
 * 85.000.000 ₫ valued yesterday, and "Quỹ khẩn cấp" (200.000.000 ₫) due six months from now.
 */
object GoalFlowSample {
    val deposit = byTotal(storedAsset("deposit", "Sổ tiết kiệm A"), "deposit")
    val fund = byTotal(storedAsset("fund", "Quỹ mở B"), "fund")

    private fun byTotal(
        asset: Asset,
        categoryId: String,
    ) = asset.copy(categoryId = categoryId, valuationMethod = ValuationMethod.TOTAL_VALUE, unit = null)

    fun valuation(
        assetId: String,
        total: String,
        day: LocalDate = LocalDate.now().minusDays(1),
        quantity: BigDecimal? = null,
        price: BigDecimal? = null,
    ) = Valuation("$assetId-$day", assetId, day, quantity, price, BigDecimal(total), "VND", ValuationSource.MANUAL, 1L)

    suspend fun add(
        platforms: PlatformRepository,
        assets: AssetRepository,
        goals: GoalRepository,
    ) {
        platforms.insert(testPlatform())
        assets.create(deposit, valuation("deposit", "200000000"))
        assets.create(fund, valuation("fund", "50000000"))
        assets.create(
            storedAsset("fpt", "FPT"),
            valuation("fpt", "85000000", quantity = BigDecimal("1000"), price = BigDecimal("85000")),
        )
        goals.create(storedGoal(month = YearMonth.now().plusMonths(6)))
    }

    /** "Quỹ khẩn cấp" holds 60% of A and all of B: 170.000.000 ₫, 85%. */
    suspend fun allocate(goals: GoalRepository) {
        goals.setAllocation(GoalAllocation("emergency", "deposit", 60), 1L)
        goals.setAllocation(GoalAllocation("emergency", "fund", 100), 1L)
    }
}

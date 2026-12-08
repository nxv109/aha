package com.aha.wealth.domain.asset.filter

import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.AssetListItem
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.Currencies
import com.aha.wealth.domain.asset.DefaultAssetCategories
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.goal.GoalAllocation
import java.math.BigDecimal
import java.time.LocalDate

/** The sample data of the F-015 spec's Success Criteria. */
object FilterSampleData {
    val categories = DefaultAssetCategories.all.associateBy { it.id }

    val savings12 =
        item(
            "s12",
            "Sổ tiết kiệm 12 tháng",
            "deposit",
            "vcb",
            "Vietcombank",
            300_000_000,
            "2026-12-01",
            "đáo hạn tháng 6",
        )
    val savingsOnline = item("sol", "Sổ tiết kiệm online", "deposit", "tcb", "Techcombank", 100_000_000, "2026-10-15")
    val fpt = item("fpt", "FPT", "stock", "tcbs", "TCBS", 50_000_000, "2026-12-05")
    val etf = item("e1", "E1VFVN30", "etf", "tcbs", "TCBS", 40_000_000, "2026-11-03")
    val goldRing =
        item("ring", "Vàng nhẫn", "gold", "home", "Két nhà", 80_000_000, "2026-08-15", status = AssetStatus.STOPPED)

    val all = listOf(savings12, savingsOnline, fpt, etf, goldRing)

    /** "Sổ tiết kiệm 12 tháng" is in the emergency fund, FPT half in the house; the others have no allocation. */
    val allocations =
        listOf(
            GoalAllocation(goalId = "emergency", assetId = "s12", percent = 100),
            GoalAllocation(goalId = "house", assetId = "fpt", percent = 50),
        )

    fun item(
        id: String,
        name: String,
        categoryId: String,
        platformId: String,
        platformName: String,
        value: Long,
        date: String,
        note: String? = null,
        status: AssetStatus = AssetStatus.TRACKED,
    ) = AssetListItem(
        asset =
            Asset(
                id = id,
                name = name,
                categoryId = categoryId,
                platformId = platformId,
                valuationMethod = ValuationMethod.TOTAL_VALUE,
                unit = null,
                currency = Currencies.VND,
                costBasis = null,
                note = note,
                status = status,
                stoppedAt = if (status == AssetStatus.STOPPED) 2L else null,
                createdAt = 1L,
                updatedAt = 1L,
            ),
        current =
            Valuation(
                id = "v-$id",
                assetId = id,
                valuationDate = LocalDate.parse(date),
                quantity = null,
                unitPrice = null,
                value = BigDecimal(value),
                currency = Currencies.VND,
                source = ValuationSource.MANUAL,
                createdAt = 1L,
            ),
        platformName = platformName,
    )
}

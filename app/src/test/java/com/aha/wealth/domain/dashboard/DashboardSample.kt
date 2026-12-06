package com.aha.wealth.domain.dashboard

import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.asset.Currencies
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.platform.Platform
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
import java.math.BigDecimal
import java.time.LocalDate

/** The sample data of the F-007 spec's Success Criteria. */
object DashboardSample {
    val vcb = Platform("vcb", "Vietcombank", PlatformType.BANK, null, PlatformStatus.ACTIVE, null, 1L, 1L)
    val tcbs = Platform("tcbs", "TCBS", PlatformType.SECURITIES, null, PlatformStatus.ACTIVE, null, 1L, 1L)
    val home = Platform("home", "Két nhà", PlatformType.CASH, null, PlatformStatus.ACTIVE, null, 1L, 1L)
    val platforms = listOf(vcb, tcbs, home)

    val saving = asset("sav", "Sổ tiết kiệm 12 tháng", "deposit", "vcb", ValuationMethod.TOTAL_VALUE, null)
    val fpt = asset("fpt", "FPT", "stock", "tcbs", ValuationMethod.QUANTITY_PRICE, AssetUnit.SHARE)
    val etf = asset("e1", "E1VFVN30", "etf", "tcbs", ValuationMethod.TOTAL_VALUE, null)
    val gold = asset("gold", "Vàng nhẫn", "gold", "home", ValuationMethod.QUANTITY_PRICE, AssetUnit.CHI)
    val assets = listOf(saving, fpt, etf, gold)

    /** FPT's older valuation, before the quick update of 05/12/2026. */
    val fptBefore = valuation("fpt-1", "fpt", day(1), "80000000", "1000", "80000")
    val fptNow = valuation("fpt-2", "fpt", day(5), "85000000", "1000", "85000", quickUpdateId = "q1")
    val valuations =
        listOf(
            valuation("sav-1", "sav", day(1), "200000000"),
            fptBefore,
            fptNow,
            valuation("e1-1", "e1", day(3), "15000000"),
            valuation("gold-1", "gold", day(3), "15000000", "2", "7500000"),
        )

    fun day(dayOfMonth: Int): LocalDate = LocalDate.of(2026, 12, dayOfMonth)

    fun stopped(
        asset: Asset,
        stoppedAt: Long,
    ) = asset.copy(status = AssetStatus.STOPPED, stoppedAt = stoppedAt)

    private fun asset(
        id: String,
        name: String,
        categoryId: String,
        platformId: String,
        method: ValuationMethod,
        unit: AssetUnit?,
    ) = Asset(
        id,
        name,
        categoryId,
        platformId,
        method,
        unit,
        Currencies.VND,
        null,
        null,
        AssetStatus.TRACKED,
        null,
        1L,
        1L,
    )

    fun valuation(
        id: String,
        assetId: String,
        date: LocalDate,
        value: String,
        quantity: String? = null,
        unitPrice: String? = null,
        quickUpdateId: String? = null,
    ) = Valuation(
        id,
        assetId,
        date,
        quantity?.let(::BigDecimal),
        unitPrice?.let(::BigDecimal),
        BigDecimal(value),
        Currencies.VND,
        ValuationSource.MANUAL,
        date.toEpochDay(),
        quickUpdateId,
    )
}

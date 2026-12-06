package com.aha.wealth.domain.asset

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.IdGenerator
import com.aha.wealth.domain.platform.Platform
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

val testZone: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")
val testToday: LocalDate = LocalDate.of(2026, 12, 6)
val testNow: Long = Instant.parse("2026-12-06T03:00:00Z").toEpochMilli()

val fixedAssetClock =
    object : Clock {
        override fun nowMillis() = testNow
    }

fun sequentialIds(): IdGenerator {
    var next = 0
    return object : IdGenerator {
        override fun newId() = "id-${++next}"
    }
}

fun testPlatform(
    id: String = "vcb",
    name: String = "Vietcombank",
    status: PlatformStatus = PlatformStatus.ACTIVE,
) = Platform(id, name, PlatformType.BANK, null, status, if (status == PlatformStatus.ARCHIVED) 1L else null, 1L, 1L)

fun storedAsset(
    id: String,
    name: String,
    platformId: String = "vcb",
    status: AssetStatus = AssetStatus.TRACKED,
) = Asset(
    id = id,
    name = name,
    categoryId = "stock",
    platformId = platformId,
    valuationMethod = ValuationMethod.QUANTITY_PRICE,
    unit = AssetUnit.SHARE,
    currency = Currencies.VND,
    costBasis = null,
    note = null,
    status = status,
    stoppedAt = if (status == AssetStatus.STOPPED) 2L else null,
    createdAt = 1L,
    updatedAt = 1L,
)

fun depositInput(
    name: String = "Sổ tiết kiệm 12 tháng",
    platformId: String? = "vcb",
    totalValue: String = "200.000.000",
    valuationDate: LocalDate = testToday,
    costBasis: String = "",
    note: String = "",
) = NewAssetInput(
    name = name,
    categoryId = "deposit",
    platformId = platformId,
    valuationMethod = ValuationMethod.TOTAL_VALUE,
    unit = null,
    quantity = "",
    unitPrice = "",
    totalValue = totalValue,
    valuationDate = valuationDate,
    costBasis = costBasis,
    note = note,
)

fun stockInput(
    name: String = "FPT",
    quantity: String = "1.000",
    unitPrice: String = "85.000",
    unit: AssetUnit? = AssetUnit.SHARE,
    categoryId: String = "stock",
) = NewAssetInput(
    name = name,
    categoryId = categoryId,
    platformId = "vcb",
    valuationMethod = ValuationMethod.QUANTITY_PRICE,
    unit = unit,
    quantity = quantity,
    unitPrice = unitPrice,
    totalValue = "",
    valuationDate = testToday,
    costBasis = "",
    note = "",
)

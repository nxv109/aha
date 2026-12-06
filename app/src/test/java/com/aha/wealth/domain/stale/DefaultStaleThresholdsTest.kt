package com.aha.wealth.domain.stale

import com.aha.wealth.domain.asset.AssetCategory
import com.aha.wealth.domain.asset.DefaultAssetCategories
import com.aha.wealth.domain.asset.ValuationMethod
import org.junit.Assert.assertEquals
import org.junit.Test

class DefaultStaleThresholdsTest {
    @Test
    fun realEstateAndBondsWaitAYearAndEveryOtherDefaultGroup35Days() {
        assertEquals(
            listOf(
                "cash" to 35,
                "deposit" to 35,
                "gold" to 35,
                "stock" to 35,
                "etf" to 35,
                "fund" to 35,
                "bond" to 365,
                "real_estate" to 365,
                "other" to 35,
            ),
            DefaultAssetCategories.all.map { it.id to it.staleAfterDays },
        )
    }

    @Test
    fun aCustomOrUnknownGroupStartsAt35Days() {
        val custom = AssetCategory("c-1", ValuationMethod.TOTAL_VALUE, AssetCategory.CUSTOM_UNITS, isDefault = false)

        assertEquals(35, custom.staleAfterDays)
        assertEquals(35, AssetCategory.unknown("gone").staleAfterDays)
        assertEquals(35, DefaultStaleThresholds.of("c-1"))
    }

    @Test
    fun theOwnerPicksAmongSixThresholds() {
        assertEquals(listOf(14, 35, 60, 90, 180, 365), DefaultStaleThresholds.ALLOWED)
    }
}

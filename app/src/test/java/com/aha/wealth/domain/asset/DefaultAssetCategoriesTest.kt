package com.aha.wealth.domain.asset

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultAssetCategoriesTest {
    @Test
    fun theNineGroupsComeInTheirFixedOrderWithTheirDefaultMethod() {
        assertEquals(
            listOf(
                "cash" to ValuationMethod.TOTAL_VALUE,
                "deposit" to ValuationMethod.TOTAL_VALUE,
                "gold" to ValuationMethod.QUANTITY_PRICE,
                "stock" to ValuationMethod.QUANTITY_PRICE,
                "etf" to ValuationMethod.QUANTITY_PRICE,
                "fund" to ValuationMethod.TOTAL_VALUE,
                "bond" to ValuationMethod.QUANTITY_PRICE,
                "real_estate" to ValuationMethod.TOTAL_VALUE,
                "other" to ValuationMethod.TOTAL_VALUE,
            ),
            DefaultAssetCategories.all.map { it.id to it.defaultMethod },
        )
    }

    @Test
    fun onlyGroupsWithUnitsCanBeValuedByQuantityTimesPrice() {
        val quantityGroups =
            DefaultAssetCategories.all.filter { it.allows(ValuationMethod.QUANTITY_PRICE) }.map { it.id }

        assertEquals(listOf("gold", "stock", "etf", "fund", "bond", "other"), quantityGroups)
        assertTrue(DefaultAssetCategories.all.all { it.allows(ValuationMethod.TOTAL_VALUE) })
        assertFalse(DefaultAssetCategories.byId("deposit")!!.allows(ValuationMethod.QUANTITY_PRICE))
    }

    @Test
    fun goldOffersChiFirstThenLuongAndGram() {
        assertEquals(
            listOf(AssetUnit.CHI, AssetUnit.LUONG, AssetUnit.GRAM),
            DefaultAssetCategories.byId("gold")!!.units,
        )
        assertEquals(listOf(AssetUnit.FUND_CERT), DefaultAssetCategories.byId("fund")!!.units)
        assertNull(DefaultAssetCategories.byId("crypto"))
    }
}

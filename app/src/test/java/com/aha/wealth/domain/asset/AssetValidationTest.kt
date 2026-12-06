package com.aha.wealth.domain.asset

import org.junit.Assert.assertEquals
import org.junit.Test

class AssetValidationTest {
    private fun errorsOf(input: NewAssetInput) =
        AssetValidation.validate(input, DefaultAssetCategories.byId(input.categoryId), testToday)

    @Test
    fun aCompleteDepositAndACompleteStockHaveNoErrors() {
        assertEquals(emptySet<AssetError>(), errorsOf(depositInput()))
        assertEquals(emptySet<AssetError>(), errorsOf(stockInput()))
    }

    @Test
    fun nameMustHaveOneToFiftyCharactersAfterTrimming() {
        assertEquals(setOf(AssetError.NameEmpty), errorsOf(depositInput(name = "   ")))
        assertEquals(emptySet<AssetError>(), errorsOf(depositInput(name = "ạ".repeat(50))))
        assertEquals(setOf(AssetError.NameTooLong), errorsOf(depositInput(name = "ạ".repeat(51))))
    }

    @Test
    fun noteMayHaveUpToFiveHundredCharacters() {
        assertEquals(emptySet<AssetError>(), errorsOf(depositInput(note = "a".repeat(500))))
        assertEquals(setOf(AssetError.NoteTooLong), errorsOf(depositInput(note = "a".repeat(501))))
    }

    @Test
    fun aPlatformMustBeChosen() {
        assertEquals(setOf(AssetError.PlatformMissing), errorsOf(depositInput(platformId = null)))
    }

    @Test
    fun theTotalValueMustBeAWholeNumberAboveZero() {
        assertEquals(emptySet<AssetError>(), errorsOf(depositInput(totalValue = "1")))
        listOf("", "0", "1,5", "abc").forEach {
            assertEquals("'$it'", setOf(AssetError.AmountInvalid), errorsOf(depositInput(totalValue = it)))
        }
    }

    @Test
    fun quantityMustBeAboveZeroWithAtMostSixDecimals() {
        assertEquals(emptySet<AssetError>(), errorsOf(stockInput(quantity = "0,123456")))
        assertEquals(emptySet<AssetError>(), errorsOf(stockInput(quantity = "1,5000000")))
        assertEquals(setOf(AssetError.QuantityTooPrecise), errorsOf(stockInput(quantity = "0,1234567")))
        listOf("", "0", "0,0").forEach {
            assertEquals("'$it'", setOf(AssetError.QuantityInvalid), errorsOf(stockInput(quantity = it)))
        }
    }

    @Test
    fun unitPriceMustBeAWholeNumberAboveZero() {
        assertEquals(emptySet<AssetError>(), errorsOf(stockInput(unitPrice = "1")))
        listOf("", "0", "85.000,5").forEach {
            assertEquals("'$it'", setOf(AssetError.PriceInvalid), errorsOf(stockInput(unitPrice = it)))
        }
    }

    @Test
    fun costBasisIsOptionalButMustBeAWholeNumberWhenGiven() {
        assertEquals(emptySet<AssetError>(), errorsOf(depositInput(costBasis = "")))
        assertEquals(emptySet<AssetError>(), errorsOf(depositInput(costBasis = "0")))
        assertEquals(setOf(AssetError.CostBasisInvalid), errorsOf(depositInput(costBasis = "-1")))
        assertEquals(setOf(AssetError.CostBasisInvalid), errorsOf(depositInput(costBasis = "1,5")))
    }

    @Test
    fun theValuationDateCannotBeAfterToday() {
        assertEquals(emptySet<AssetError>(), errorsOf(depositInput(valuationDate = testToday.minusDays(1))))
        assertEquals(setOf(AssetError.DateInFuture), errorsOf(depositInput(valuationDate = testToday.plusDays(1))))
    }

    @Test
    fun theMethodAndUnitMustSuitTheGroup() {
        assertEquals(setOf(AssetError.CategoryUnknown), errorsOf(depositInput().copy(categoryId = "crypto")))
        assertEquals(
            setOf(AssetError.MethodNotAllowed),
            errorsOf(stockInput(categoryId = "deposit", unit = null)),
        )
        assertEquals(setOf(AssetError.UnitInvalid), errorsOf(stockInput(unit = AssetUnit.LUONG)))
        assertEquals(setOf(AssetError.UnitInvalid), errorsOf(stockInput(unit = null)))
        assertEquals(emptySet<AssetError>(), errorsOf(stockInput(categoryId = "fund", unit = AssetUnit.FUND_CERT)))
    }

    @Test
    fun everyProblemIsReportedAtOnce() {
        assertEquals(
            setOf(AssetError.NameEmpty, AssetError.PlatformMissing, AssetError.AmountInvalid),
            errorsOf(depositInput(name = "", platformId = null, totalValue = "")),
        )
    }
}

package com.aha.wealth.domain.asset

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

/** V1 add, V2 one valuation a day, V7 a missing asset. */
class AddValuationUseCaseTest {
    private val fpt = storedAsset("fpt", "FPT")
    private val deposit =
        storedAsset("sav", "Sổ tiết kiệm").copy(
            categoryId = "deposit",
            valuationMethod = ValuationMethod.TOTAL_VALUE,
            unit = null,
        )

    private fun first(assetId: String) =
        Valuation(
            "v-$assetId",
            assetId,
            testToday.minusDays(5),
            if (assetId == "fpt") BigDecimal("1000") else null,
            if (assetId == "fpt") BigDecimal("85000") else null,
            BigDecimal("85000000"),
            Currencies.VND,
            ValuationSource.MANUAL,
            1L,
        )

    private fun repository(vararg assets: Asset) = InMemoryAssetRepository(assets.toList(), assets.map { first(it.id) })

    private fun useCase(assets: AssetRepository) =
        AddValuationUseCase(assets, sequentialIds(), fixedAssetClock, testZone)

    @Test
    fun aQuantityAssetGetsAValuationOfTodayWithItsNewQuantityAndPrice() =
        runTest {
            val assets = repository(fpt)

            val result =
                useCase(assets)("fpt", ValuationInput(quantity = "1.500", unitPrice = "90.000", date = testToday))

            val expected =
                Valuation(
                    "id-1",
                    "fpt",
                    testToday,
                    BigDecimal("1500"),
                    BigDecimal("90000"),
                    BigDecimal("135000000"),
                    Currencies.VND,
                    ValuationSource.MANUAL,
                    testNow,
                )
            assertEquals(ValuationResult.Saved(expected), result)
            assertEquals(expected, assets.observeById("fpt").first()?.current)
            assertEquals(2, assets.valuationCount("fpt"))
        }

    @Test
    fun aTotalValueAssetKeepsNoQuantityAndMayBeWorthZero() =
        runTest {
            val assets = repository(deposit)

            useCase(assets)("sav", ValuationInput(amount = "0", date = testToday))

            val stored = assets.observeById("sav").first()?.current
            assertEquals(
                Triple(null, null, BigDecimal("0")),
                Triple(stored?.quantity, stored?.unitPrice, stored?.value),
            )
        }

    @Test
    fun aValuationOnADayThatAlreadyHasOneReplacesIt() =
        runTest {
            val assets = repository(deposit)

            useCase(assets)("sav", ValuationInput(amount = "206.000.000", date = testToday.minusDays(5)))

            assertEquals(listOf("id-1" to BigDecimal("206000000")), assets.valuations.map { it.id to it.value })
        }

    @Test
    fun anOlderDayOnlyJoinsTheHistory() =
        runTest {
            val assets = repository(deposit)

            useCase(assets)("sav", ValuationInput(amount = "1", date = testToday.minusYears(3)))

            assertEquals(
                BigDecimal("85000000"),
                assets
                    .observeById("sav")
                    .first()
                    ?.current
                    ?.value,
            )
            assertEquals(2, assets.valuationCount("sav"))
        }

    @Test
    fun invalidNumbersOrATomorrowDateStoreNothing() =
        runTest {
            val assets = repository(fpt)

            val result =
                useCase(assets)("fpt", ValuationInput(quantity = "0", unitPrice = "", date = testToday.plusDays(1)))

            assertEquals(
                ValuationResult.Invalid(
                    setOf(AssetError.QuantityInvalid, AssetError.PriceInvalid, AssetError.DateInFuture),
                ),
                result,
            )
            assertEquals(1, assets.valuationCount("fpt"))
        }

    @Test
    fun aStoppedOrMissingAssetGetsNoValuation() =
        runTest {
            val assets = repository(storedAsset("fpt", "FPT", status = AssetStatus.STOPPED))
            val input = ValuationInput(quantity = "1", unitPrice = "1", date = testToday)

            assertEquals(ValuationResult.AssetStopped, useCase(assets)("fpt", input))
            assertEquals(ValuationResult.NotFound, useCase(assets)("gone", input))
            assertEquals(1, assets.valuations.size)
        }
}

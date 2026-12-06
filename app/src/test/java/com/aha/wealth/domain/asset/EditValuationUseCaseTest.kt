package com.aha.wealth.domain.asset

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

/** V2 dates on edit, V3 edit, V4 delete, V7 missing. */
class EditValuationUseCaseTest {
    private val fpt = storedAsset("fpt", "FPT")

    private fun valuation(
        id: String,
        daysAgo: Long,
        price: String = "85000",
        source: ValuationSource = ValuationSource.MANUAL,
    ) = Valuation(
        id,
        "fpt",
        testToday.minusDays(daysAgo),
        BigDecimal("1000"),
        BigDecimal(price),
        BigDecimal(price).multiply(BigDecimal("1000")),
        Currencies.VND,
        source,
        7L,
    )

    private val older = valuation("older", 30, "80000", ValuationSource.CSV_IMPORT)
    private val latest = valuation("latest", 1, "90000")

    private fun repository(
        asset: Asset = fpt,
        vararg valuations: Valuation = arrayOf(older, latest),
    ) = InMemoryAssetRepository(listOf(asset), valuations.toList())

    private fun update(assets: AssetRepository) = UpdateValuationUseCase(assets, fixedAssetClock, testZone)

    private fun input(
        price: String = "81.000",
        daysAgo: Long = 30,
    ) = ValuationInput(quantity = "1.000", unitPrice = price, date = testToday.minusDays(daysAgo))

    @Test
    fun anEditedValuationKeepsItsIdAndCreationTimeAndBecomesTyped() =
        runTest {
            val assets = repository()

            val result = update(assets)("older", input(daysAgo = 40))

            val expected =
                older.copy(
                    valuationDate = testToday.minusDays(40),
                    unitPrice = BigDecimal("81000"),
                    value = BigDecimal("81000000"),
                    source = ValuationSource.MANUAL,
                )
            assertEquals(ValuationResult.Saved(expected), result)
            assertEquals(expected, assets.getValuation("older"))
        }

    @Test
    fun editingAQuickUpdateValuationUnlinksItFromThatQuickUpdate() =
        runTest {
            val assets = repository(fpt, older.copy(quickUpdateId = "q1"), latest)

            update(assets)("older", input())

            assertEquals(null, assets.getValuation("older")?.quickUpdateId)
        }

    @Test
    fun movingAValuationOntoAnotherValuationsDayIsRefused() =
        runTest {
            val assets = repository()

            assertEquals(
                ValuationResult.Invalid(setOf(AssetError.DateTaken)),
                update(assets)("older", input(daysAgo = 1)),
            )
            assertEquals(older, assets.getValuation("older"))
        }

    @Test
    fun editingTheLatestValuationChangesTheCurrentValueAndAStoppedAssetMayBeEdited() =
        runTest {
            val assets = repository(storedAsset("fpt", "FPT", status = AssetStatus.STOPPED))

            update(assets)("latest", input(price = "95.000", daysAgo = 1))

            assertEquals(
                BigDecimal("95000000"),
                assets
                    .observeById("fpt")
                    .first()
                    ?.current
                    ?.value,
            )
        }

    @Test
    fun anEditIsCheckedLikeANewValuation() =
        runTest {
            val assets = repository()

            assertEquals(
                ValuationResult.Invalid(setOf(AssetError.PriceInvalid, AssetError.DateInFuture)),
                update(assets)("latest", input(price = "0", daysAgo = -1)),
            )
            assertEquals(ValuationResult.NotFound, update(assets)("gone", input()))
        }

    @Test
    fun deletingTheLatestValuationFallsBackToThePreviousOneEvenWhenStopped() =
        runTest {
            val assets = repository(storedAsset("fpt", "FPT", status = AssetStatus.STOPPED))

            assertEquals(ValuationResult.Deleted(latest), DeleteValuationUseCase(assets)("latest"))

            assertEquals(older, assets.observeById("fpt").first()?.current)
        }

    @Test
    fun theOnlyValuationIsKeptAndAMissingOneIsReported() =
        runTest {
            val assets = repository(fpt, latest)

            assertEquals(ValuationResult.LastValuation, DeleteValuationUseCase(assets)("latest"))
            assertEquals(ValuationResult.NotFound, DeleteValuationUseCase(assets)("gone"))
            assertEquals(listOf(latest), assets.valuations)
        }
}

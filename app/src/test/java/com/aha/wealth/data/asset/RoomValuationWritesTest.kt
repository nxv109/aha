package com.aha.wealth.data.asset

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.aha.wealth.core.database.AhaDatabase
import com.aha.wealth.core.database.withAhaSetup
import com.aha.wealth.data.platform.PlatformEntity
import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

/** F-006: the valuation writes behind V1–V4. */
class RoomValuationWritesTest {
    private val database =
        Room
            .inMemoryDatabaseBuilder<AhaDatabase>()
            .setDriver(BundledSQLiteDriver())
            .withAhaSetup()
            .build()
    private val repository = RoomAssetRepository(database.assetDao())

    private val dec1 = LocalDate.of(2026, 12, 1)
    private val dec6 = LocalDate.of(2026, 12, 6)

    private fun deposit(id: String) =
        Asset(
            id = id,
            name = "Sổ $id",
            categoryId = "deposit",
            platformId = "vcb",
            valuationMethod = ValuationMethod.TOTAL_VALUE,
            unit = null,
            currency = "VND",
            costBasis = null,
            note = null,
            status = AssetStatus.TRACKED,
            stoppedAt = null,
            createdAt = 1L,
            updatedAt = 1L,
        )

    private fun valuation(
        id: String,
        date: LocalDate,
        value: String,
        assetId: String = "sav",
        createdAt: Long = 5L,
    ) = Valuation(id, assetId, date, null, null, BigDecimal(value), "VND", ValuationSource.MANUAL, createdAt)

    @Before
    fun addTheAsset() =
        runTest {
            database.platformDao().insert(
                PlatformEntity(
                    "vcb",
                    "Vietcombank",
                    "vietcombank",
                    PlatformType.BANK,
                    null,
                    PlatformStatus.ACTIVE,
                    null,
                    1L,
                    1L,
                ),
            )
            repository.create(deposit("sav"), valuation("first", dec1, "200000000"))
        }

    @After
    fun closeDatabase() = database.close()

    private suspend fun dates() = repository.observeValuations("sav").first().map { it.id to it.valuationDate }

    private suspend fun currentValue() =
        repository
            .observeById("sav")
            .first()
            ?.current
            ?.value

    @Test
    fun aNewerValuationBecomesTheCurrentValueAndAnOlderOneOnlyJoinsTheHistory() =
        runTest {
            repository.addValuation(valuation("dec6", dec6, "206000000"))
            assertEquals(BigDecimal("206000000"), currentValue())

            repository.addValuation(valuation("nov1", dec1.minusMonths(1), "190000000"))

            assertEquals(BigDecimal("206000000"), currentValue())
            assertEquals(listOf("dec6" to dec6, "first" to dec1, "nov1" to dec1.minusMonths(1)), dates())
        }

    @Test
    fun aValuationIsFoundByItsAssetAndDate() =
        runTest {
            repository.create(deposit("other"), valuation("other-first", dec6, "1", assetId = "other"))

            assertEquals("first", repository.findValuationOn("sav", dec1)?.id)
            assertNull(repository.findValuationOn("sav", dec6))
            assertEquals(valuation("first", dec1, "200000000"), repository.getValuation("first"))
            assertNull(repository.getValuation("gone"))
        }

    @Test
    fun replacingTheValuationOfADateKeepsOneValuationThatDay() =
        runTest {
            repository.addValuation(valuation("again", dec1, "201000000", createdAt = 9L), replacingId = "first")

            assertEquals(listOf("again" to dec1), dates())
            assertEquals(BigDecimal("201000000"), currentValue())
        }

    @Test
    fun aFailedReplacementKeepsTheOldValuation() =
        runTest {
            val failed =
                runCatching {
                    repository.addValuation(valuation("bad", dec1, "1", assetId = "nobody"), replacingId = "first")
                }.isFailure

            assertTrue(failed)
            assertEquals(listOf("first" to dec1), dates())
        }

    @Test
    fun anEditedValuationKeepsItsIdAndADeletedOneLeavesTheOthers() =
        runTest {
            repository.addValuation(valuation("dec6", dec6, "206000000"))

            repository.updateValuation(valuation("dec6", dec6.minusDays(1), "205000000"))
            assertEquals(valuation("dec6", dec6.minusDays(1), "205000000"), repository.getValuation("dec6"))
            assertEquals(BigDecimal("205000000"), currentValue())

            repository.deleteValuation("dec6")
            assertEquals(listOf("first" to dec1), dates())
            assertEquals(BigDecimal("200000000"), currentValue())
        }
}

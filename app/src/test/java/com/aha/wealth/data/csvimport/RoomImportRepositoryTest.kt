package com.aha.wealth.data.csvimport

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.aha.wealth.core.database.AhaDatabase
import com.aha.wealth.core.database.withAhaSetup
import com.aha.wealth.data.asset.RoomAssetRepository
import com.aha.wealth.data.platform.RoomPlatformRepository
import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.platform.Platform
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class RoomImportRepositoryTest {
    private val database =
        Room
            .inMemoryDatabaseBuilder<AhaDatabase>()
            .setDriver(BundledSQLiteDriver())
            .withAhaSetup()
            .build()
    private val repository = RoomImportRepository(database.importDao())
    private val assets = RoomAssetRepository(database.assetDao())
    private val platforms = RoomPlatformRepository(database.platformDao())

    @After
    fun close() = database.close()

    private fun platform(
        id: String,
        name: String,
    ) = Platform(id, name, PlatformType.OTHER, null, PlatformStatus.ACTIVE, null, 1L, 1L)

    private fun asset(
        id: String,
        platformId: String,
    ) = Asset(
        id,
        "Tài sản $id",
        "deposit",
        platformId,
        ValuationMethod.TOTAL_VALUE,
        null,
        "VND",
        null,
        null,
        AssetStatus.TRACKED,
        null,
        1L,
        1L,
    )

    private fun valuation(
        id: String,
        assetId: String,
    ) = Valuation(
        id,
        assetId,
        LocalDate.of(2026, 12, 9),
        null,
        null,
        BigDecimal("1000"),
        "VND",
        ValuationSource.CSV_IMPORT,
        1L,
    )

    @Test
    fun aWholeImportIsWrittenAndReadsBack() =
        runTest {
            repository.saveAll(
                listOf(platform("p1", "Vietcombank"), platform("p2", "VPS")),
                listOf(asset("a1", "p1"), asset("a2", "p2"), asset("a3", "p2")),
                listOf(valuation("v1", "a1"), valuation("v2", "a2"), valuation("v3", "a3")),
            )

            assertEquals(
                setOf("Vietcombank", "VPS"),
                platforms
                    .observeAll()
                    .first()
                    .map { it.name }
                    .toSet(),
            )
            assertEquals(3, assets.observeAll().first().size)
            assertEquals(
                ValuationSource.CSV_IMPORT,
                assets
                    .observeValuations("a3")
                    .first()
                    .single()
                    .source,
            )
        }

    @Test
    fun aFailureOnTheLastRowLeavesNothingWritten() =
        runTest {
            val failure =
                runCatching {
                    repository.saveAll(
                        listOf(platform("p1", "Vietcombank")),
                        listOf(asset("a1", "p1"), asset("a2", "p1")),
                        listOf(valuation("v1", "a1"), valuation("v1", "a2")),
                    )
                }

            assertTrue(failure.isFailure)
            assertEquals(emptyList<Platform>(), platforms.observeAll().first())
            assertEquals(0, assets.observeAll().first().size)
        }
}

package com.aha.wealth.data.asset

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import app.cash.turbine.test
import com.aha.wealth.core.database.AhaDatabase
import com.aha.wealth.core.database.withAhaSetup
import com.aha.wealth.data.platform.PlatformEntity
import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.platform.PlatformHoldings
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class RoomPlatformUsageReaderTest {
    private val database =
        Room
            .inMemoryDatabaseBuilder<AhaDatabase>()
            .setDriver(BundledSQLiteDriver())
            .withAhaSetup()
            .build()
    private val repository = RoomAssetRepository(database.assetDao())
    private val reader = RoomPlatformUsageReader(database.assetDao(), database.categoryDao())

    @Before
    fun addPlatforms() =
        runTest {
            listOf("vcb" to "Vietcombank", "tcbs" to "TCBS", "empty" to "Trống").forEach { (id, name) ->
                database.platformDao().insert(
                    PlatformEntity(
                        id,
                        name,
                        name.lowercase(),
                        PlatformType.BANK,
                        null,
                        PlatformStatus.ACTIVE,
                        null,
                        1L,
                        1L,
                    ),
                )
            }
        }

    @After
    fun closeDatabase() = database.close()

    private suspend fun add(
        id: String,
        platformId: String,
        categoryId: String,
        value: String,
        status: AssetStatus = AssetStatus.TRACKED,
    ) = repository.create(
        Asset(
            id = id,
            name = id,
            categoryId = categoryId,
            platformId = platformId,
            valuationMethod = ValuationMethod.TOTAL_VALUE,
            unit = null,
            currency = "VND",
            costBasis = null,
            note = null,
            status = status,
            stoppedAt = if (status == AssetStatus.STOPPED) 2L else null,
            createdAt = 1L,
            updatedAt = 1L,
        ),
        Valuation(
            "v-$id",
            id,
            LocalDate.of(2026, 12, 6),
            null,
            null,
            BigDecimal(value),
            "VND",
            ValuationSource.MANUAL,
            1L,
        ),
    )

    @Test
    fun holdingsSumTrackedAssetsPerPlatformWithGroupsByValue() =
        runTest {
            add("sav", "vcb", "deposit", "200000000")
            add("gold", "vcb", "gold", "300000000")
            add("cash", "vcb", "cash", "50000000")
            add("cash-2", "vcb", "cash", "250000000")
            add("old", "vcb", "stock", "900000000", AssetStatus.STOPPED)
            add("fpt", "tcbs", "stock", "85000000")

            assertEquals(
                mapOf(
                    "vcb" to Triple(BigDecimal("800000000"), 4, listOf("cash", "gold", "deposit")),
                    "tcbs" to Triple(BigDecimal("85000000"), 1, listOf("stock")),
                ),
                reader.observeHoldings().first().mapValues { (_, holdings) ->
                    Triple(holdings.totalValue, holdings.assetCount, holdings.categories.map { it.id })
                },
            )
        }

    @Test
    fun groupsWithTheSameValueFollowTheGroupOrder() =
        runTest {
            add("gold", "vcb", "gold", "100")
            add("sav", "vcb", "deposit", "100")

            assertEquals(
                listOf("deposit", "gold"),
                reader
                    .observeHoldings()
                    .first()
                    .getValue("vcb")
                    .categories
                    .map { it.id },
            )
        }

    @Test
    fun aCustomGroupComesWithItsNameAfterTheDefaultGroupsWhenValuesTie() =
        runTest {
            database.categoryDao().insert(
                AssetCategoryEntity(
                    "c1",
                    false,
                    "Tiền điện tử",
                    "TOTAL_VALUE",
                    100,
                    "tiền điện tử",
                    "ACTIVE",
                    null,
                    1L,
                    1L,
                    35,
                    true,
                ),
            )
            add("btc", "vcb", "c1", "100")
            add("sav", "vcb", "other", "100")

            val categories =
                reader
                    .observeHoldings()
                    .first()
                    .getValue("vcb")
                    .categories

            assertEquals(listOf("other", "c1"), categories.map { it.id })
            assertEquals("Tiền điện tử", categories.last().name)
        }

    @Test
    fun holdingsFollowNewAssets() =
        runTest {
            reader.observeHoldings().test {
                assertEquals(emptyMap<String, PlatformHoldings>(), awaitItem())
                add("sav", "vcb", "deposit", "200000000")
                assertEquals(BigDecimal("200000000"), awaitItem().getValue("vcb").totalValue)
            }
        }

    @Test
    fun onlyTrackedAssetsAreActiveButAStoppedOneStillCountsAsHistory() =
        runTest {
            add("sav", "vcb", "deposit", "1")
            add("old", "tcbs", "stock", "1", AssetStatus.STOPPED)

            assertEquals(1, reader.activeAssetCount("vcb"))
            assertEquals(0, reader.activeAssetCount("tcbs"))
            assertTrue(reader.hasAnyAsset("vcb"))
            assertTrue(reader.hasAnyAsset("tcbs"))
            assertFalse(reader.hasAnyAsset("empty"))
        }
}

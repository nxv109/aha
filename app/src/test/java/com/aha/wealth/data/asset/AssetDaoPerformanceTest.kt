package com.aha.wealth.data.asset

import androidx.room3.Room
import androidx.room3.useReaderConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.aha.wealth.core.database.AhaDatabase
import com.aha.wealth.core.database.withAhaSetup
import com.aha.wealth.data.platform.PlatformEntity
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/**
 * NFR Capacity of the brief (F-007 spec, DAO level): 20 platforms, 100 assets, 120 monthly valuations each.
 * Asset `i` is worth `(i + 1) × 1000 + month` in month `0..119`; every tenth asset has a second valuation on its
 * last day, written later and worth 7 more, which must win as A8 says.
 */
class AssetDaoPerformanceTest {
    private val database =
        Room
            .inMemoryDatabaseBuilder<AhaDatabase>()
            .setDriver(BundledSQLiteDriver())
            .withAhaSetup()
            .build()
    private val dao = database.assetDao()

    @After
    fun closeDatabase() = database.close()

    private suspend fun seed() {
        repeat(PLATFORMS) { p ->
            database.platformDao().insert(
                PlatformEntity("p$p", "P$p", "p$p", PlatformType.BANK, null, PlatformStatus.ACTIVE, null, 1L, 1L),
            )
        }
        repeat(ASSETS) { i ->
            dao.insertAsset(
                AssetEntity(
                    "a$i",
                    "A$i",
                    "a$i",
                    "deposit",
                    "p${i % PLATFORMS}",
                    "TOTAL_VALUE",
                    null,
                    "VND",
                    null,
                    null,
                    "TRACKED",
                    null,
                    1L,
                    1L,
                ),
            )
            repeat(MONTHS) { m ->
                dao.insertValuation(valuation("a$i-$m", "a$i", FIRST_DAY + m * 30L, (i + 1) * 1000 + m, createdAt = m))
            }
            if (i % 10 == 0) {
                val last = MONTHS - 1
                dao.insertValuation(
                    valuation("a$i-late", "a$i", FIRST_DAY + last * 30L, (i + 1) * 1000 + last + 7, createdAt = 999),
                )
            }
        }
    }

    private fun valuation(
        id: String,
        assetId: String,
        day: Long,
        value: Int,
        createdAt: Int,
    ) = ValuationEntity(id, assetId, day, null, null, value.toString(), "VND", "MANUAL", createdAt.toLong())

    @Test
    fun everyAssetGetsItsLatestValuationAndTheTotalAddsUp() =
        runTest {
            seed()

            val rows = dao.observeAllWithCurrentValuation().first()

            assertEquals(ASSETS, rows.size)
            rows.forEach { row ->
                val i =
                    row.asset.id
                        .removePrefix("a")
                        .toInt()
                val late = if (i % 10 == 0) 7 else 0
                assertEquals(row.asset.id, ((i + 1) * 1000 + MONTHS - 1 + late).toString(), row.current.value)
            }
            // Σ (i + 1) × 1000 = 5.050.000; 100 × 119 = 11.900; 10 × 7 = 70.
            assertEquals(BigDecimal("5061970"), rows.sumOf { BigDecimal(it.current.value) })
        }

    @Test
    fun theCurrentValuationQueryFindsValuationsThroughTheAssetDateIndex() =
        runTest {
            seed()

            val plan = queryPlan(WITH_CURRENT_VALUATION)

            assertTrue(plan.toString(), plan.any { it.contains("valuation USING INDEX $ASSET_DATE_INDEX") })
            assertFalse(plan.toString(), plan.any { it.startsWith("SCAN valuation") || it.startsWith("SCAN v") })
        }

    @Test
    fun theValueOnADayQueryAlsoFindsValuationsThroughTheAssetDateIndex() =
        runTest {
            seed()

            val plan = queryPlan(VALUES_ON_DAY)

            assertTrue(plan.toString(), plan.any { it.contains("valuation USING INDEX $ASSET_DATE_INDEX") })
            assertFalse(plan.toString(), plan.any { it.startsWith("SCAN valuation") || it.startsWith("SCAN v") })
            assertEquals(ASSETS, dao.observeValuesOn(FIRST_DAY + 60 * 30L).first().size)
        }

    private suspend fun queryPlan(sql: String): List<String> =
        database.useReaderConnection { connection ->
            connection.usePrepared("EXPLAIN QUERY PLAN $sql") { statement ->
                buildList { while (statement.step()) add(statement.getText(3)) }
            }
        }

    private companion object {
        const val PLATFORMS = 20
        const val ASSETS = 100
        const val MONTHS = 120
        const val FIRST_DAY = 16_000L
        const val ASSET_DATE_INDEX = "index_valuation_asset_id_valuation_date"
    }
}

package com.aha.wealth.data.asset

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.aha.wealth.core.database.AhaDatabase
import com.aha.wealth.core.database.withAhaSetup
import com.aha.wealth.data.goal.GoalAllocationEntity
import com.aha.wealth.data.goal.GoalEntity
import com.aha.wealth.data.platform.PlatformEntity
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AssetDaoTest {
    private val database =
        Room
            .inMemoryDatabaseBuilder<AhaDatabase>()
            .setDriver(BundledSQLiteDriver())
            .withAhaSetup()
            .build()
    private val dao = database.assetDao()
    private val platformDao = database.platformDao()

    @After
    fun closeDatabase() = database.close()

    private val platform =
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
        )

    private val asset =
        AssetEntity(
            id = "a1",
            name = "Sổ tiết kiệm",
            nameKey = "sổ tiết kiệm",
            categoryId = "deposit",
            platformId = "vcb",
            valuationMethod = "TOTAL_VALUE",
            unit = null,
            currency = "VND",
            costBasis = "190000000",
            note = "12 tháng",
            status = "TRACKED",
            stoppedAt = null,
            createdAt = 1L,
            updatedAt = 2L,
        )

    private val valuation =
        ValuationEntity("v1", "a1", 20_000L, null, null, "200000000", "VND", "MANUAL", 3L)

    @Test
    fun aNewDatabaseHasTheNineDefaultGroupsInTheirFixedOrder() =
        runTest {
            val groups = dao.categories().map { "${it.id}|${it.defaultMethod}|${it.isDefault}|${it.name}" }

            assertEquals(
                listOf(
                    "cash|TOTAL_VALUE|true|null",
                    "deposit|TOTAL_VALUE|true|null",
                    "gold|QUANTITY_PRICE|true|null",
                    "stock|QUANTITY_PRICE|true|null",
                    "etf|QUANTITY_PRICE|true|null",
                    "fund|TOTAL_VALUE|true|null",
                    "bond|QUANTITY_PRICE|true|null",
                    "real_estate|TOTAL_VALUE|true|null",
                    "other|TOTAL_VALUE|true|null",
                ),
                groups,
            )
        }

    @Test
    fun anAssetAndItsValuationAreStoredWithEveryField() =
        runTest {
            platformDao.insert(platform)
            dao.insertAsset(asset)
            dao.insertValuation(valuation)

            assertEquals(asset, dao.getAsset("a1"))
            assertEquals(listOf(valuation), dao.valuations("a1"))
        }

    @Test
    fun aPlatformThatStillHoldsAnAssetCannotBeDeleted() =
        runTest {
            platformDao.insert(platform)
            dao.insertAsset(asset)

            val deleteFailed = runCatching { platformDao.deleteById("vcb") }.isFailure

            assertTrue(deleteFailed)
            assertEquals(platform, platformDao.getById("vcb"))
        }

    @Test
    fun deletingAnAssetRemovesItsValuations() =
        runTest {
            platformDao.insert(platform)
            dao.insertAsset(asset)
            dao.insertValuation(valuation)

            dao.deleteAsset("a1")

            assertNull(dao.getAsset("a1"))
            assertEquals(emptyList<ValuationEntity>(), dao.valuations("a1"))
        }

    @Test
    fun anAssetIsStoredTogetherWithItsValuationAndGoalShares() =
        runTest {
            platformDao.insert(platform)
            database.goalDao().insertGoal(
                GoalEntity(
                    "emergency",
                    "Quỹ khẩn cấp",
                    "quỹ khẩn cấp",
                    "200000000",
                    "VND",
                    null,
                    null,
                    "ACTIVE",
                    null,
                    1L,
                    1L,
                ),
            )

            dao.insertAssetWithValuation(asset, valuation, listOf(GoalAllocationEntity("emergency", "a1", 60, 1L, 1L)))

            assertEquals(asset, dao.getAsset("a1"))
            assertEquals(listOf(valuation), dao.valuations("a1"))
            assertEquals(listOf(GoalAllocationEntity("emergency", "a1", 60, 1L, 1L)), database.goalDao().allocations())
        }

    @Test
    fun aGoalShareThatCannotBeStoredLeavesNoAssetAndNoValuation() =
        runTest {
            platformDao.insert(platform)

            val failed =
                runCatching {
                    dao.insertAssetWithValuation(
                        asset,
                        valuation,
                        listOf(GoalAllocationEntity("gone", "a1", 60, 1L, 1L)),
                    )
                }.isFailure

            assertTrue(failed)
            assertNull(dao.getAsset("a1"))
            assertEquals(emptyList<ValuationEntity>(), dao.valuations("a1"))
        }
}

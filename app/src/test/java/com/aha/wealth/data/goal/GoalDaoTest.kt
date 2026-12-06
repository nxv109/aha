package com.aha.wealth.data.goal

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import app.cash.turbine.test
import com.aha.wealth.core.database.AhaDatabase
import com.aha.wealth.core.database.withAhaSetup
import com.aha.wealth.data.asset.AssetEntity
import com.aha.wealth.data.asset.ValuationEntity
import com.aha.wealth.data.platform.PlatformEntity
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GoalDaoTest {
    private val database =
        Room
            .inMemoryDatabaseBuilder<AhaDatabase>()
            .setDriver(BundledSQLiteDriver())
            .withAhaSetup()
            .build()
    private val dao = database.goalDao()

    @After
    fun closeDatabase() = database.close()

    private fun goal(
        id: String,
        name: String = id,
    ) = GoalEntity(id, name, name.lowercase(), "200000000", "VND", "2027-06", null, "ACTIVE", null, 1L, 1L)

    private fun allocation(
        goalId: String,
        assetId: String,
        percent: Int,
    ) = GoalAllocationEntity(goalId, assetId, percent, 1L, 1L)

    private fun asset(id: String) =
        AssetEntity(id, id, id, "deposit", "vcb", "TOTAL_VALUE", null, "VND", null, null, "TRACKED", null, 1L, 1L)

    @Before
    fun addAssetsAndGoals() =
        runTest {
            database.platformDao().insert(
                PlatformEntity("vcb", "VCB", "vcb", PlatformType.BANK, null, PlatformStatus.ACTIVE, null, 1L, 1L),
            )
            listOf("deposit", "fund").forEach { id ->
                database.assetDao().insertAssetWithValuation(
                    asset(id),
                    ValuationEntity("v-$id", id, 20000L, null, null, "100", "VND", "MANUAL", 1L),
                )
            }
            dao.insertGoal(goal("emergency", "Quỹ khẩn cấp"))
            dao.insertGoal(goal("car", "Mua xe"))
        }

    @Test
    fun theSameGoalAndAssetHoldOneShareThatALaterWriteReplaces() =
        runTest {
            dao.upsertAllocation(allocation("emergency", "deposit", 60))
            dao.upsertAllocation(allocation("emergency", "deposit", 70))

            assertEquals(listOf(allocation("emergency", "deposit", 70)), dao.allocations())
        }

    @Test
    fun deletingAnAssetOrAGoalDeletesItsShares() =
        runTest {
            dao.upsertAllocation(allocation("emergency", "deposit", 60))
            dao.upsertAllocation(allocation("emergency", "fund", 100))
            dao.upsertAllocation(allocation("car", "fund", 50))

            database.assetDao().deleteAsset("fund")
            assertEquals(listOf(allocation("emergency", "deposit", 60)), dao.allocations())

            dao.deleteGoal("emergency")
            assertTrue(dao.allocations().isEmpty())
            assertNull(dao.getGoal("emergency"))
        }

    @Test
    fun replacingTheSharesOfAnAssetIsAllOrNothing() =
        runTest {
            dao.upsertAllocation(allocation("emergency", "deposit", 60))

            val failed =
                runCatching {
                    dao.replaceAssetAllocations(
                        "deposit",
                        listOf(allocation("car", "deposit", 20), allocation("missing-goal", "deposit", 10)),
                    )
                }
            assertTrue(failed.isFailure)
            assertEquals(listOf(allocation("emergency", "deposit", 60)), dao.allocations())

            dao.replaceAssetAllocations("deposit", listOf(allocation("car", "deposit", 20)))
            assertEquals(listOf(allocation("car", "deposit", 20)), dao.allocations())
        }

    @Test
    fun theSharesAreObservedAgainWhenAnAssetIsDeleted() =
        runTest {
            dao.upsertAllocation(allocation("emergency", "fund", 100))

            dao.observeAllocations().test {
                assertEquals(1, awaitItem().size)
                database.assetDao().deleteAsset("fund")
                assertEquals(emptyList<GoalAllocationEntity>(), awaitItem())
            }
        }

    @Test
    fun aGoalIsFoundByItsNameKey() =
        runTest {
            assertEquals("car", dao.findByNameKey("mua xe")?.id)
            assertNull(dao.findByNameKey("nghỉ hưu"))
        }
}

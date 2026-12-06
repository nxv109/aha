package com.aha.wealth.data.goal

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.aha.wealth.core.database.AhaDatabase
import com.aha.wealth.core.database.withAhaSetup
import com.aha.wealth.data.asset.AssetEntity
import com.aha.wealth.data.asset.ValuationEntity
import com.aha.wealth.data.platform.PlatformEntity
import com.aha.wealth.domain.goal.Goal
import com.aha.wealth.domain.goal.GoalAllocation
import com.aha.wealth.domain.goal.GoalStatus
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal
import java.time.YearMonth

class RoomGoalRepositoryTest {
    private val database =
        Room
            .inMemoryDatabaseBuilder<AhaDatabase>()
            .setDriver(BundledSQLiteDriver())
            .withAhaSetup()
            .build()
    private val repository = RoomGoalRepository(database.goalDao())

    @After
    fun closeDatabase() = database.close()

    private val emergency =
        Goal(
            id = "emergency",
            name = "Quỹ khẩn cấp",
            targetAmount = BigDecimal("200000000"),
            targetMonth = YearMonth.of(2027, 6),
            description = "Sáu tháng chi tiêu",
            status = GoalStatus.PAUSED,
            statusChangedAt = 5L,
            createdAt = 1L,
            updatedAt = 2L,
        )
    private val car =
        emergency.copy(
            id = "car",
            name = "Mua xe",
            targetMonth = null,
            description = null,
            status = GoalStatus.ACTIVE,
            statusChangedAt = null,
        )

    @Before
    fun addAssetAndGoals() =
        runTest {
            database.platformDao().insert(
                PlatformEntity("vcb", "VCB", "vcb", PlatformType.BANK, null, PlatformStatus.ACTIVE, null, 1L, 1L),
            )
            database.assetDao().insertAssetWithValuation(
                AssetEntity(
                    "deposit",
                    "Sổ A",
                    "sổ a",
                    "deposit",
                    "vcb",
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
                ValuationEntity("v", "deposit", 20000L, null, null, "200000000", "VND", "MANUAL", 1L),
            )
            repository.create(emergency)
            repository.create(car)
        }

    @Test
    fun aGoalReadsBackWithEveryField() =
        runTest {
            assertEquals(
                listOf(emergency, car),
                repository
                    .observeGoals()
                    .first()
                    .sortedBy { it.name }
                    .reversed(),
            )
            assertEquals(car, repository.get("car"))
            assertEquals(emergency, repository.findByNameKey("quỹ khẩn cấp"))
        }

    @Test
    fun deletingAGoalDeletesItsAllocations() =
        runTest {
            repository.setAllocation(GoalAllocation("emergency", "deposit", 60), now = 10L)
            repository.setAllocation(GoalAllocation("car", "deposit", 20), now = 10L)

            repository.delete("emergency")

            assertNull(repository.get("emergency"))
            assertEquals(listOf(GoalAllocation("car", "deposit", 20)), repository.allocations())
        }

    @Test
    fun changingAPercentKeepsWhenTheAllocationWasCreated() =
        runTest {
            repository.setAllocation(GoalAllocation("emergency", "deposit", 60), now = 10L)
            repository.setAllocation(GoalAllocation("emergency", "deposit", 70), now = 20L)

            assertEquals(
                listOf(GoalAllocationEntity("emergency", "deposit", 70, 10L, 20L)),
                database.goalDao().allocations(),
            )
        }

    @Test
    fun replacingTheAllocationsOfAnAssetDropsTheGoalsLeftOut() =
        runTest {
            repository.setAllocation(GoalAllocation("emergency", "deposit", 60), now = 10L)

            repository.replaceAssetAllocations("deposit", mapOf("emergency" to 60, "car" to 30), now = 20L)
            assertEquals(
                listOf(
                    GoalAllocationEntity("emergency", "deposit", 60, 10L, 10L),
                    GoalAllocationEntity("car", "deposit", 30, 20L, 20L),
                ),
                database
                    .goalDao()
                    .allocations()
                    .sortedBy { it.goalId }
                    .reversed(),
            )

            repository.replaceAssetAllocations("deposit", mapOf("car" to 30), now = 30L)
            assertEquals(listOf(GoalAllocation("car", "deposit", 30)), repository.observeAllocations().first())

            repository.removeAllocation("car", "deposit")
            assertEquals(emptyList<GoalAllocation>(), repository.allocations())
        }
}

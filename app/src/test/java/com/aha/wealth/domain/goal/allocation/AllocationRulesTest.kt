package com.aha.wealth.domain.goal.allocation

import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.goal.GoalAllocation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class AllocationRulesTest {
    private val allocations =
        listOf(
            GoalAllocation("emergency", "deposit", 60),
            GoalAllocation("paused-car", "deposit", 30),
            GoalAllocation("emergency", "fund", 100),
        )

    @Test
    fun theFreePartCountsEveryGoalWhateverItsStatus() {
        assertEquals(10, AllocationRules.freePercent("deposit", allocations))
        assertEquals(40, AllocationRules.freePercent("deposit", allocations, exceptGoalId = "paused-car"))
        assertEquals(100, AllocationRules.freePercent("stock", allocations))
    }

    @Test
    fun aShareUpToTheFreePartIsAllowedAndOneMoreIsNot() {
        assertNull(AllocationRules.check(AssetStatus.TRACKED, current = 0, wanted = 10, free = 10))
        assertEquals(
            AllocationError.Exceeds(10),
            AllocationRules.check(AssetStatus.TRACKED, current = 0, wanted = 11, free = 10),
        )
    }

    @Test
    fun aShareIsAWholeNumberFromOneToOneHundred() {
        assertEquals(AllocationError.NotWhole, AllocationRules.check(AssetStatus.TRACKED, 0, 0, 100))
        assertEquals(AllocationError.NotWhole, AllocationRules.check(AssetStatus.TRACKED, 0, 101, 100))
        assertEquals(42, AllocationRules.parsePercent(" 42 "))
        listOf("", "0", "101", "4,5", "-1", "abc").forEach { assertNull(it, AllocationRules.parsePercent(it)) }
    }

    @Test
    fun aStoppedAssetMayOnlyShrinkItsShare() {
        assertNull(AllocationRules.check(AssetStatus.STOPPED, current = 60, wanted = 40, free = 100))
        assertNull(AllocationRules.check(AssetStatus.STOPPED, current = 60, wanted = 60, free = 100))
        assertEquals(
            AllocationError.StoppedCannotGrow,
            AllocationRules.check(AssetStatus.STOPPED, current = 60, wanted = 61, free = 100),
        )
    }

    @Test
    fun theSuggestedShareCoversWhatIsMissingWithinTheFreePart() {
        assertEquals(36, AllocationRules.suggestedPercent(100, BigDecimal("30000000"), BigDecimal("85000000")))
        assertEquals(15, AllocationRules.suggestedPercent(40, BigDecimal("30000000"), BigDecimal("200000000")))
        assertEquals(40, AllocationRules.suggestedPercent(40, BigDecimal("300000000"), BigDecimal("200000000")))
        assertNull(AllocationRules.suggestedPercent(40, null, BigDecimal("200000000")))
        assertNull(AllocationRules.suggestedPercent(40, BigDecimal("1"), BigDecimal.ZERO))
    }
}

package com.aha.wealth.domain.goal.allocation

import com.aha.wealth.domain.asset.AssetStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class GoalProgressTest {
    private fun allocated(
        value: String,
        percent: Int,
        status: AssetStatus = AssetStatus.TRACKED,
    ) = AllocatedAsset(
        assetId = "$value-$percent",
        name = "Tài sản",
        platformName = "Nền tảng",
        status = status,
        currentValue = BigDecimal(value),
        percent = percent,
    )

    @Test
    fun theSampleHoldsSixtyPercentOfTheDepositAndAllOfTheFund() {
        val progress =
            GoalProgress.of(
                BigDecimal("200000000"),
                listOf(allocated("200000000", 60), allocated("50000000", 100)),
            )

        assertEquals(BigDecimal("170000000"), progress.held)
        assertEquals(85, progress.percent)
        assertEquals(BigDecimal("30000000"), progress.missing)
    }

    @Test
    fun theHeldAmountIsRoundedOnlyAfterAddingTheShares() {
        val third = List(3) { allocated("100", 33) }

        assertEquals(BigDecimal("99"), GoalProgress.of(BigDecimal("1000"), third).held)
        assertEquals(BigDecimal("2"), GoalProgress.of(BigDecimal("1000"), List(3) { allocated("5", 15) }).held)
    }

    @Test
    fun aStoppedAssetHoldsNothing() {
        val progress =
            GoalProgress.of(
                BigDecimal("200000000"),
                listOf(allocated("200000000", 60), allocated("50000000", 100, AssetStatus.STOPPED)),
            )

        assertEquals(BigDecimal("120000000"), progress.held)
        assertEquals(BigDecimal.ZERO, allocated("50000000", 100, AssetStatus.STOPPED).amount)
    }

    @Test
    fun thePercentIsFlooredAndMayPassOneHundred() {
        assertEquals(84, GoalProgress.of(BigDecimal("200000000"), listOf(allocated("169999999", 100))).percent)
        assertEquals(250, GoalProgress.of(BigDecimal("100"), listOf(allocated("250", 100))).percent)
    }

    @Test
    fun aGoalWithEnoughHasNothingMissing() {
        assertNull(GoalProgress.of(BigDecimal("100"), listOf(allocated("100", 100))).missing)
        assertNull(GoalProgress.of(BigDecimal("100"), listOf(allocated("300", 50))).missing)
        assertEquals(BigDecimal("100"), GoalProgress.of(BigDecimal("100"), emptyList()).missing)
    }

    @Test
    fun theUnallocatedPartNeverGoesBelowZero() {
        assertEquals(BigDecimal("165000000"), Unallocated.of(BigDecimal("335000000"), BigDecimal("170000000")))
        assertEquals(BigDecimal.ZERO, Unallocated.of(BigDecimal("100"), BigDecimal("101")))
    }
}

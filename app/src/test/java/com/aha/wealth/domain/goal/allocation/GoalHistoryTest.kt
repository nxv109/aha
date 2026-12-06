package com.aha.wealth.domain.goal.allocation

import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.AssetTimeline
import com.aha.wealth.domain.asset.DatedValue
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.history.MonthlyPoint
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

/** M10: six months of progress, each month valued with today's shares. */
class GoalHistoryTest {
    private val today = LocalDate.of(2026, 12, 6)

    private fun timeline(
        id: String,
        vararg values: Pair<String, Long>,
        status: AssetStatus = AssetStatus.TRACKED,
        stoppedAt: Long? = null,
    ) = AssetTimeline(
        id,
        status,
        stoppedAt,
        values.map { DatedValue(LocalDate.parse(it.first), BigDecimal(it.second)) },
    )

    private fun point(
        month: String,
        value: Long,
    ) = MonthlyPoint(YearMonth.parse(month), BigDecimal(value))

    @Test
    fun sixMonthsAtMostEachWithTodaysShares() {
        val deposit = timeline("deposit", "2025-01-10" to 100_000_000, "2026-09-15" to 200_000_000)
        val fund = timeline("fund", "2026-10-02" to 40_000_000, "2026-12-01" to 50_000_000)

        val points =
            GoalHistory.lastSixMonths(
                mapOf("deposit" to 60, "fund" to 100),
                listOf(deposit, fund),
                today,
                testZone,
            )

        assertEquals(
            listOf(
                point("2026-07", 60_000_000),
                point("2026-08", 60_000_000),
                point("2026-09", 120_000_000),
                point("2026-10", 160_000_000),
                point("2026-11", 160_000_000),
                point("2026-12", 170_000_000),
            ),
            points,
        )
    }

    @Test
    fun itStartsAtTheFirstValuationOfTheAllocatedAssets() {
        val fund = timeline("fund", "2026-10-02" to 40_000_000)
        val other = timeline("other", "2020-01-01" to 1_000_000)

        val points = GoalHistory.lastSixMonths(mapOf("fund" to 50), listOf(fund, other), today, testZone)

        assertEquals(listOf("2026-10", "2026-11", "2026-12"), points.map { it.month.toString() })
        assertEquals(BigDecimal(20_000_000), points.first().value)
    }

    @Test
    fun aStoppedAssetCountsUntilItStoppedAndTheLastPointMatchesWhatIsHeld() {
        val stoppedOnNovember20 =
            LocalDate
                .of(2026, 11, 20)
                .atStartOfDay(testZone)
                .toInstant()
                .toEpochMilli()
        val fund =
            timeline("fund", "2026-10-02" to 40_000_000, status = AssetStatus.STOPPED, stoppedAt = stoppedOnNovember20)

        val points = GoalHistory.lastSixMonths(mapOf("fund" to 100), listOf(fund), today, testZone)

        assertEquals(listOf(point("2026-10", 40_000_000), point("2026-11", 0), point("2026-12", 0)), points)
    }

    @Test
    fun eachPointIsRoundedAfterAddingAndNoAllocationGivesNoPoint() {
        val a = timeline("a", "2026-12-01" to 5)
        val b = timeline("b", "2026-12-01" to 5)

        assertEquals(
            listOf(point("2026-12", 2)),
            GoalHistory.lastSixMonths(mapOf("a" to 15, "b" to 15), listOf(a, b), today, testZone),
        )
        assertEquals(emptyList<MonthlyPoint>(), GoalHistory.lastSixMonths(emptyMap(), listOf(a), today, testZone))
    }
}

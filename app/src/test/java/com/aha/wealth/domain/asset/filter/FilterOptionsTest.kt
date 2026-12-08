package com.aha.wealth.domain.asset.filter

import com.aha.wealth.domain.goal.Goal
import com.aha.wealth.domain.goal.GoalStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.YearMonth

/** F9 of F-015: the platforms and goals the sheet offers. */
class FilterOptionsTest {
    private fun goal(
        id: String,
        month: YearMonth? = null,
        status: GoalStatus = GoalStatus.ACTIVE,
        changedAt: Long? = null,
    ) = Goal(id, id, BigDecimal("1000"), month, null, status, changedAt, 0, 0)

    @Test
    fun everyPlatformWithAnAssetInAnyStatusByName() {
        val options = FilterOptions.of(FilterSampleData.all, emptyList())

        assertEquals(listOf("Két nhà", "TCBS", "Techcombank", "Vietcombank"), options.platforms.map { it.name })
        assertEquals(listOf("home", "tcbs", "tcb", "vcb"), options.platforms.map { it.id })
    }

    @Test
    fun goalsFollowTheGoalTabOrderActiveFirst() {
        val goals =
            listOf(
                goal("Mua nhà"),
                goal("Đã xong", status = GoalStatus.COMPLETED, changedAt = 5),
                goal("Học phí", month = YearMonth.of(2027, 9)),
                goal("Tạm dừng", status = GoalStatus.PAUSED, changedAt = 9),
            )

        val options = FilterOptions.of(FilterSampleData.all, goals)

        assertEquals(listOf("Học phí", "Mua nhà", "Tạm dừng", "Đã xong"), options.goals.map { it.name })
    }

    @Test
    fun noGoalsMeansNoGoalChoice() {
        assertTrue(FilterOptions.of(FilterSampleData.all, emptyList()).goals.isEmpty())
    }
}

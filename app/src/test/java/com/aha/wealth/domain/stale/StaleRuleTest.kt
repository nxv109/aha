package com.aha.wealth.domain.stale

import com.aha.wealth.domain.asset.AssetStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class StaleRuleTest {
    private val today = LocalDate.of(2026, 12, 5)

    private fun staleDays(
        daysAgo: Long,
        threshold: Int,
        status: AssetStatus = AssetStatus.TRACKED,
    ) = StaleRule.staleDays(status, today.minusDays(daysAgo), threshold, today)

    @Test
    fun aValuationRecordedTodayIsZeroDaysOld() {
        assertEquals(0, StaleRule.ageDays(today, today))
        assertEquals(38, StaleRule.ageDays(LocalDate.of(2026, 10, 28), today))
        assertNull(staleDays(daysAgo = 0, threshold = 14))
    }

    @Test
    fun anAssetTurnsStaleOnlyOnceItIsOlderThanItsGroupsThreshold() {
        assertNull(staleDays(daysAgo = 35, threshold = 35))
        assertEquals(36, staleDays(daysAgo = 36, threshold = 35))
    }

    @Test
    fun aYearlyGroupWaitsAFullYear() {
        assertNull(staleDays(daysAgo = 365, threshold = 365))
        assertEquals(366, staleDays(daysAgo = 366, threshold = 365))
    }

    @Test
    fun aStoppedAssetIsNeverStale() {
        assertNull(staleDays(daysAgo = 400, threshold = 35, status = AssetStatus.STOPPED))
    }
}

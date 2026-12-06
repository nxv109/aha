package com.aha.wealth.domain.stale

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class StaleSummaryTest {
    @Test
    fun theShareOfStaleValueRoundsHalfUpToOneDecimal() {
        assertEquals(
            StaleSummary(1, BigDecimal("60000000"), BigDecimal("4.6")),
            StaleSummary.of(listOf(BigDecimal("60000000")), total = BigDecimal("1318500000")),
        )
    }

    @Test
    fun severalStaleAssetsAddUp() {
        assertEquals(
            StaleSummary(2, BigDecimal("135000000"), BigDecimal("32.1")),
            StaleSummary.of(listOf(BigDecimal("60000000"), BigDecimal("75000000")), total = BigDecimal("420000000")),
        )
    }

    @Test
    fun aTotalOfZeroGivesZeroPercent() {
        assertEquals(
            StaleSummary(1, BigDecimal.ZERO, BigDecimal("0.0")),
            StaleSummary.of(listOf(BigDecimal.ZERO), total = BigDecimal.ZERO),
        )
    }

    @Test
    fun noStaleAssetMeansNoSummary() {
        assertNull(StaleSummary.of(emptyList(), total = BigDecimal("420000000")))
    }
}

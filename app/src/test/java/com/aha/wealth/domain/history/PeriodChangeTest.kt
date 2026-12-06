package com.aha.wealth.domain.history

import com.aha.wealth.domain.history.WealthHistorySample.point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

/** W7 of F-010: the last point minus the first, and its share of the first, 1 decimal half-up. */
class PeriodChangeTest {
    @Test
    fun theSampleRoseBy79MillionOr36Point7Percent() {
        assertEquals(
            PeriodChange(BigDecimal("79000000"), BigDecimal("36.7")),
            PeriodChange.of(WealthHistorySample.expected),
        )
    }

    @Test
    fun aFallHasANegativeAmountAndPercent() {
        assertEquals(
            PeriodChange(BigDecimal("-8000000"), BigDecimal("-2.1")),
            PeriodChange.of(listOf(point(2026, 11, "380000000"), point(2026, 12, "372000000"))),
        )
    }

    @Test
    fun thePercentRoundsHalfUp() {
        // 1 / 8 = 12.5 %; 1 / 16 = 6.25 % → 6.3 %.
        assertEquals(BigDecimal("6.3"), PeriodChange.of(listOf(point(2026, 11, "16"), point(2026, 12, "17")))?.percent)
    }

    @Test
    fun aFirstPointOfZeroHasNoPercent() {
        assertEquals(
            PeriodChange(BigDecimal("50"), null),
            PeriodChange.of(listOf(point(2026, 11, "0"), point(2026, 12, "50"))),
        )
    }

    @Test
    fun noChangeIsZero() {
        val change = PeriodChange.of(listOf(point(2026, 11, "100"), point(2026, 12, "100.00")))
        assertEquals(0, change?.amount?.signum())
    }

    @Test
    fun fewerThanTwoPointsHaveNoChange() {
        assertNull(PeriodChange.of(emptyList()))
        assertNull(PeriodChange.of(listOf(point(2026, 12, "100"))))
    }
}

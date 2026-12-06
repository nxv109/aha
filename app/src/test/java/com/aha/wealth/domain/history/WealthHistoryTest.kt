package com.aha.wealth.domain.history

import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.AssetTimeline
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.history.WealthHistorySample.point
import com.aha.wealth.domain.history.WealthHistorySample.timeline
import com.aha.wealth.domain.history.WealthHistorySample.value
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

/** W1–W4 of F-010: one point per calendar month, each the sum of the counted assets' latest valuations. */
class WealthHistoryTest {
    private fun monthly(
        vararg assets: AssetTimeline,
        today: LocalDate = WealthHistorySample.today,
    ) = WealthHistory.monthly(assets.toList(), today, testZone)

    @Test
    fun theSampleOfTheSpecGivesOnePointPerMonthFromSeptember() {
        assertEquals(
            WealthHistorySample.expected,
            WealthHistory.monthly(WealthHistorySample.assets, WealthHistorySample.today, testZone),
        )
    }

    @Test
    fun noValuationGivesNoPoint() {
        assertEquals(emptyList<MonthlyPoint>(), monthly())
        assertEquals(emptyList<MonthlyPoint>(), monthly(timeline("a")))
    }

    @Test
    fun aPastMonthCountsUpToItsLastDayAndTheCurrentMonthUpToToday() {
        // W2: 29/02/2028 is in February of a leap year; 31/03 ends a 31-day month; 10/04 is after today.
        val asset =
            timeline(
                "a",
                value(LocalDate.of(2028, 2, 1), "100"),
                value(LocalDate.of(2028, 2, 29), "200"),
                value(LocalDate.of(2028, 3, 31), "300"),
                value(LocalDate.of(2028, 4, 5), "400"),
                value(LocalDate.of(2028, 4, 10), "500"),
            )
        assertEquals(
            listOf(point(2028, 2, "200"), point(2028, 3, "300"), point(2028, 4, "400")),
            monthly(asset, today = LocalDate.of(2028, 4, 6)),
        )
    }

    @Test
    fun theLatestValuationUpToTheDayCountsAndOfTwoOnOneDayTheLaterCreated() {
        // W3: valuations come sorted by date, then by creation; the last one of a day wins (A8).
        val asset =
            timeline(
                "a",
                value(LocalDate.of(2026, 10, 3), "100"),
                value(LocalDate.of(2026, 10, 20), "150"),
                value(LocalDate.of(2026, 10, 20), "170"),
                value(LocalDate.of(2026, 11, 2), "200"),
            )
        assertEquals(
            listOf(point(2026, 10, "170"), point(2026, 11, "200"), point(2026, 12, "200")),
            monthly(asset),
        )
    }

    @Test
    fun anAssetAddedLaterCountsFromTheMonthOfItsFirstValuation() {
        // W4: a valuation dated before the asset was created still counts; the timeline knows only valuation dates.
        val early = timeline("a", value(LocalDate.of(2026, 10, 1), "100"))
        val late = timeline("b", value(LocalDate.of(2026, 11, 30), "50"))
        assertEquals(
            listOf(point(2026, 10, "100"), point(2026, 11, "150"), point(2026, 12, "150")),
            monthly(early, late),
        )
    }

    @Test
    fun aStoppedAssetStopsCountingAtTheEndOfTheMonthItStoppedIn() {
        // W4: stopped on 15/11 → counted at 31/10, not at 30/11 nor today.
        val stopped =
            timeline("a", value(LocalDate.of(2026, 10, 1), "100"))
                .copy(status = AssetStatus.STOPPED, stoppedAt = WealthHistorySample.goldStoppedAt)
        val tracked = timeline("b", value(LocalDate.of(2026, 10, 1), "10"))
        assertEquals(
            listOf(point(2026, 10, "110"), point(2026, 11, "10"), point(2026, 12, "10")),
            monthly(stopped, tracked),
        )
    }

    @Test
    fun theStopDayIsTheDayOnThisDevicesClock() {
        // 30/11/2026 20:00 UTC is already 01/12 in Hồ Chí Minh: the asset still counts on 30/11.
        val stoppedAt = Instant.parse("2026-11-30T20:00:00Z").toEpochMilli()
        val stopped =
            timeline("a", value(LocalDate.of(2026, 11, 1), "100"))
                .copy(status = AssetStatus.STOPPED, stoppedAt = stoppedAt)
        val tracked = timeline("b", value(LocalDate.of(2026, 11, 1), "1"))
        assertEquals(listOf(point(2026, 11, "101"), point(2026, 12, "1")), monthly(stopped, tracked))
    }

    @Test
    fun anAssetThatWasStoppedThenReopenedCountsAsIfItNeverStopped() {
        // W4: reopening sets the status back to TRACKED; a kept stoppedAt is ignored.
        val reopened =
            timeline("a", value(LocalDate.of(2026, 10, 1), "100"))
                .copy(stoppedAt = WealthHistorySample.goldStoppedAt)
        assertEquals(
            listOf(point(2026, 10, "100"), point(2026, 11, "100"), point(2026, 12, "100")),
            monthly(reopened),
        )
    }

    @Test
    fun aMonthWithNoCountedAssetIsWorthZero() {
        val stopped =
            timeline("a", value(LocalDate.of(2026, 10, 1), "100"))
                .copy(status = AssetStatus.STOPPED, stoppedAt = WealthHistorySample.goldStoppedAt)
        assertEquals(
            listOf(point(2026, 10, "100"), point(2026, 11, "0"), point(2026, 12, "0")),
            monthly(stopped),
        )
    }
}

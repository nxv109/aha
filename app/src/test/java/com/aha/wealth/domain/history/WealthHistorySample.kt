package com.aha.wealth.domain.history

import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.AssetTimeline
import com.aha.wealth.domain.asset.DatedValue
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

/** The sample data of the F-010 spec's Success Criteria; today is 05/12/2026. */
object WealthHistorySample {
    val today: LocalDate = LocalDate.of(2026, 12, 5)

    /** 15/11/2026, 10:00 in Hồ Chí Minh. */
    val goldStoppedAt: Long = Instant.parse("2026-11-15T03:00:00Z").toEpochMilli()

    val saving =
        timeline("sav", value(LocalDate.of(2026, 9, 15), "200000000"), value(LocalDate.of(2026, 11, 20), "204000000"))
    val fpt = timeline("fpt", value(LocalDate.of(2026, 10, 10), "80000000"), value(today, "90000000"))
    val gold =
        timeline("gold", value(LocalDate.of(2026, 9, 1), "15000000"))
            .copy(status = AssetStatus.STOPPED, stoppedAt = goldStoppedAt)
    val assets = listOf(saving, fpt, gold)

    val expected =
        listOf(
            point(2026, 9, "215000000"),
            point(2026, 10, "295000000"),
            point(2026, 11, "284000000"),
            point(2026, 12, "294000000"),
        )

    fun timeline(
        id: String,
        vararg valuations: DatedValue,
    ) = AssetTimeline(id, AssetStatus.TRACKED, null, valuations.toList())

    fun value(
        date: LocalDate,
        value: String,
    ) = DatedValue(date, BigDecimal(value))

    fun point(
        year: Int,
        month: Int,
        value: String,
    ) = MonthlyPoint(YearMonth.of(year, month), BigDecimal(value))
}

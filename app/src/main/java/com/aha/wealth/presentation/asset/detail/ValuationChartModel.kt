package com.aha.wealth.presentation.asset.detail

import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationMethod
import java.math.BigDecimal
import java.math.MathContext
import java.time.LocalDate

/** The history chart of S7: points in 0..1 (x by date, y by value), and the ends for the screen reader. */
data class ValuationChartModel(
    val points: List<Point>,
    val firstDate: LocalDate,
    val lastDate: LocalDate,
    val firstValue: BigDecimal,
    val lastValue: BigDecimal,
) {
    data class Point(
        val x: Float,
        val y: Float,
    )

    companion object {
        private const val MIDDLE = 0.5f

        /** Null below 2 valuations. Values stay [BigDecimal] until the last step; only the 0..1 ratio becomes `Float`. */
        fun of(
            valuations: List<Valuation>,
            method: ValuationMethod,
        ): ValuationChartModel? {
            if (valuations.size < 2) return null
            val sorted = valuations.sortedBy { it.valuationDate }
            val values =
                sorted.map {
                    if (method ==
                        ValuationMethod.QUANTITY_PRICE
                    ) {
                        it.unitPrice ?: it.value
                    } else {
                        it.value
                    }
                }
            val firstDay = sorted.first().valuationDate.toEpochDay()
            val days = sorted.last().valuationDate.toEpochDay() - firstDay
            val min = values.min()
            val range = values.max() - min
            val points =
                sorted.zip(values) { valuation, value ->
                    Point(
                        x =
                            if (days ==
                                0L
                            ) {
                                MIDDLE
                            } else {
                                (valuation.valuationDate.toEpochDay() - firstDay).toFloat() / days
                            },
                        y =
                            if (range.signum() ==
                                0
                            ) {
                                MIDDLE
                            } else {
                                (value - min).divide(range, MathContext.DECIMAL64).toFloat()
                            },
                    )
                }
            return ValuationChartModel(
                points,
                sorted.first().valuationDate,
                sorted.last().valuationDate,
                values.first(),
                values.last(),
            )
        }
    }
}

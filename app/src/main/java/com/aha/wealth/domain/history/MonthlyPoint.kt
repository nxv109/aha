package com.aha.wealth.domain.history

import java.math.BigDecimal
import java.time.YearMonth

/** The total of the assets counted at the end of [month], or today for the current month (W1–W3 of F-010). */
data class MonthlyPoint(
    val month: YearMonth,
    val value: BigDecimal,
)

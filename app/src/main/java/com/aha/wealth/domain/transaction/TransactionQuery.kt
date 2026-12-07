package com.aha.wealth.domain.transaction

import java.time.LocalDate

/** H-S1's period chips, counted back from today. */
enum class TransactionPeriod {
    THIS_MONTH,
    THREE_MONTHS,
    THIS_YEAR,
    ALL,
    ;

    /** The first day the period covers; null for [ALL]. */
    fun start(today: LocalDate): LocalDate? =
        when (this) {
            THIS_MONTH -> today.withDayOfMonth(1)
            THREE_MONTHS -> today.withDayOfMonth(1).minusMonths(2)
            THIS_YEAR -> today.withDayOfYear(1)
            ALL -> null
        }
}

/** What H-S1 shows: a period, a search, the filter sheet's type and platform, and S7's asset chip. */
data class TransactionQuery(
    val period: TransactionPeriod = TransactionPeriod.THREE_MONTHS,
    val text: String = "",
    val type: TransactionType? = null,
    val platformId: String? = null,
    val assetId: String? = null,
)

package com.aha.wealth.domain.quickupdate

import java.time.LocalDate

/** One saved quick update (F-005): the day every valuation of it carries, and what the owner did per asset. */
data class QuickUpdate(
    val id: String,
    val valuationDate: LocalDate,
    val savedAt: Long,
    val editedCount: Int,
    val unchangedCount: Int,
)

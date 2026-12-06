package com.aha.wealth.domain.quickupdate

import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.Valuation
import java.time.LocalDate

/** One tracked asset on S8 with its current (newest) valuation and, when stale, its age in days (F-008). */
data class QuickUpdateRow(
    val asset: Asset,
    val current: Valuation,
    val staleDays: Int? = null,
) {
    /** U3: the newest valuation is after [date], so the row is read-only and writes nothing. */
    fun isLocked(date: LocalDate): Boolean = current.valuationDate.isAfter(date)
}

/** U4: a row that is not locked is in exactly one of these states. */
sealed interface RowEntry {
    data object Untouched : RowEntry

    data object Unchanged : RowEntry

    /** [first] is the amount, or the quantity of a quantity × price asset; [second] is its price. */
    data class Edited(
        val first: String,
        val second: String = "",
    ) : RowEntry
}

/** "n/N": rows edited or unchanged out of the rows that are not locked. */
data class Progress(
    val done: Int,
    val total: Int,
)

/** What the owner has done on S8 so far: the update date and the state of each row they touched. */
data class QuickUpdateDraft(
    val date: LocalDate,
    val entries: Map<String, RowEntry> = emptyMap(),
) {
    fun entryOf(row: QuickUpdateRow): RowEntry =
        if (row.isLocked(date)) RowEntry.Untouched else entries[row.asset.id] ?: RowEntry.Untouched

    /** U5, U6, U7: numbers in a field make the row edited; clearing every field makes it untouched again. */
    fun type(
        row: QuickUpdateRow,
        first: String,
        second: String = "",
    ): QuickUpdateDraft =
        with(row, if (first.isBlank() && second.isBlank()) RowEntry.Untouched else RowEntry.Edited(first, second))

    /** U7: "Không đổi" drops the numbers and marks the row; a second tap unmarks it. */
    fun toggleUnchanged(row: QuickUpdateRow): QuickUpdateDraft =
        with(row, if (entryOf(row) == RowEntry.Unchanged) RowEntry.Untouched else RowEntry.Unchanged)

    /** U8: every untouched row that is not locked becomes unchanged. */
    fun markRestUnchanged(rows: List<QuickUpdateRow>): QuickUpdateDraft =
        copy(
            entries =
                entries +
                    rows
                        .filter { !it.isLocked(date) && entryOf(it) == RowEntry.Untouched }
                        .associate { it.asset.id to RowEntry.Unchanged },
        )

    /** U2, U3: a new date; rows it locks lose what was typed in them. */
    fun withDate(
        date: LocalDate,
        rows: List<QuickUpdateRow>,
    ): QuickUpdateDraft {
        val locked = rows.filter { it.isLocked(date) }.map { it.asset.id }.toSet()
        return QuickUpdateDraft(date, entries - locked)
    }

    fun progress(rows: List<QuickUpdateRow>): Progress {
        val open = rows.filterNot { it.isLocked(date) }
        return Progress(done = open.count { entryOf(it) != RowEntry.Untouched }, total = open.size)
    }

    private fun with(
        row: QuickUpdateRow,
        entry: RowEntry,
    ): QuickUpdateDraft =
        when {
            row.isLocked(date) -> this
            entry == RowEntry.Untouched -> copy(entries = entries - row.asset.id)
            else -> copy(entries = entries + (row.asset.id to entry))
        }
}

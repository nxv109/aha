package com.aha.wealth.domain.quickupdate

import com.aha.wealth.domain.asset.AssetError
import com.aha.wealth.domain.asset.ValuationInput
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.ValuationRules
import java.math.BigDecimal
import java.time.LocalDate

/** U11: the new value minus the current one, its percent, and whether it is a big jump. */
data class RowChange(
    val amount: BigDecimal,
    val percent: BigDecimal?,
    val isBigJump: Boolean,
)

/** The numbers of one row, checked with the F-006 valuation rules. */
object QuickUpdateRules {
    /** U5, U6: what an edited row stands for; a blank field of a quantity × price row takes the current number. */
    fun input(
        row: QuickUpdateRow,
        entry: RowEntry.Edited,
        date: LocalDate,
    ): ValuationInput =
        when (row.asset.valuationMethod) {
            ValuationMethod.TOTAL_VALUE -> {
                ValuationInput(amount = entry.first, date = date)
            }

            ValuationMethod.QUANTITY_PRICE -> {
                ValuationInput(
                    quantity = entry.first.ifBlank { row.current.quantity.asTyped() },
                    unitPrice = entry.second.ifBlank { row.current.unitPrice.asTyped() },
                    date = date,
                )
            }
        }

    fun errors(
        row: QuickUpdateRow,
        entry: RowEntry.Edited,
        date: LocalDate,
        today: LocalDate,
    ): Set<AssetError> = ValuationRules.validate(row.asset.valuationMethod, input(row, entry, date), today)

    /** The value the row would save: typed, copied for an unchanged row, nothing for an untouched or invalid one. */
    fun newValue(
        row: QuickUpdateRow,
        entry: RowEntry,
    ): BigDecimal? =
        when (entry) {
            RowEntry.Untouched -> {
                null
            }

            RowEntry.Unchanged -> {
                row.current.value
            }

            is RowEntry.Edited -> {
                ValuationRules.value(
                    row.asset.valuationMethod,
                    input(row, entry, row.current.valuationDate),
                )
            }
        }

    fun change(
        row: QuickUpdateRow,
        entry: RowEntry,
    ): RowChange? {
        val newValue = newValue(row, entry) ?: return null
        val current = row.current.value
        return RowChange(
            amount = ValuationRules.change(newValue, current),
            percent = ValuationRules.changePercent(newValue, current),
            isBigJump = ValuationRules.isBigJump(newValue, current),
        )
    }

    /** A stored number as the owner would type it: "," as the decimal mark, no trailing zeros. */
    private fun BigDecimal?.asTyped(): String =
        this
            ?.stripTrailingZeros()
            ?.toPlainString()
            ?.replace('.', ',')
            .orEmpty()
}

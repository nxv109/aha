package com.aha.wealth.presentation.asset.detail

import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationInput
import java.math.RoundingMode
import java.time.LocalDate

/** The sheet's text fields for [valuation]'s numbers on [date]: "," as the decimal mark, whole đồng for the amount. */
internal fun Valuation.toInput(date: LocalDate) =
    ValuationInput(
        quantity =
            quantity
                ?.stripTrailingZeros()
                ?.toPlainString()
                ?.replace('.', ',')
                .orEmpty(),
        unitPrice = unitPrice?.toPlainString().orEmpty(),
        amount = value.setScale(0, RoundingMode.HALF_UP).toPlainString(),
        date = date,
    )

/** The digits of a money field. A leading minus from a negative keypad result (F-027) is kept, so the field fails its check. */
internal fun String.amountDigits(): String = (if (startsWith('-')) "-" else "") + filter(Char::isDigit)

/** Digits with at most one decimal comma; a dot from the keypad's decimal key counts as the comma. */
internal fun String.decimal(): String {
    val kept = replace('.', ',').filter { it.isDigit() || it == ',' }
    val comma = kept.indexOf(',')
    return if (comma < 0) kept else kept.substring(0, comma + 1) + kept.substring(comma + 1).replace(",", "")
}

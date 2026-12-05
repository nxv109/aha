package com.aha.wealth.core.designsystem

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object MoneyFormatter {
    private const val VND_SUFFIX = " ₫"

    fun formatVnd(amount: BigDecimal): String {
        val wholeDong = amount.setScale(0, RoundingMode.HALF_UP)
        return vndPattern().format(wholeDong) + VND_SUFFIX
    }

    private fun vndPattern(): DecimalFormat {
        val symbols =
            DecimalFormatSymbols(Locale.ROOT).apply {
                groupingSeparator = '.'
                minusSign = '-'
            }
        return DecimalFormat("#,##0", symbols)
    }
}

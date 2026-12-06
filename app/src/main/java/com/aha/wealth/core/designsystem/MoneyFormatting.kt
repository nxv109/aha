package com.aha.wealth.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.math.BigDecimal

/**
 * F-009 H7: formats a read-only amount inside a longer text (a row, a snackbar, a description), masked while amounts
 * are hidden. Screens never call [MoneyFormatter.formatVnd] themselves.
 */
@Composable
fun rememberMoneyFormatter(): (BigDecimal) -> String {
    val visibility = LocalAmountVisibility.current
    return remember(visibility) {
        { amount -> if (visibility == AmountVisibility.HIDDEN) MaskedAmount.TEXT else MoneyFormatter.formatVnd(amount) }
    }
}

/** H6: an amount being typed, or worked out from what is typed in the same form or sheet; never masked. */
@Composable
fun rememberEnteredMoneyFormatter(): (BigDecimal) -> String = remember { MoneyFormatter::formatVnd }

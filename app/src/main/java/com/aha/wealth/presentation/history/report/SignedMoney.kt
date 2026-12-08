package com.aha.wealth.presentation.history.report

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.aha.wealth.core.designsystem.AmountVisibility
import com.aha.wealth.core.designsystem.LocalAmountVisibility
import com.aha.wealth.core.designsystem.rememberMoneyFormatter
import java.math.BigDecimal

/** H-S2's amounts: "+5.000.000 ₫", "−5.000.000 ₫", "0 ₫"; while amounts are hidden only "•••••• ₫", with no sign. */
@Composable
internal fun rememberSignedMoney(): (BigDecimal) -> String {
    val money = rememberMoneyFormatter()
    val hidden = LocalAmountVisibility.current == AmountVisibility.HIDDEN
    return remember(money, hidden) {
        { amount -> if (hidden) money(amount) else signOf(amount) + money(amount.abs()) }
    }
}

private fun signOf(amount: BigDecimal): String =
    when (amount.signum()) {
        1 -> "+"
        -1 -> "−"
        else -> ""
    }

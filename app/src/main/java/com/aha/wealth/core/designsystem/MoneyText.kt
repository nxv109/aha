package com.aha.wealth.core.designsystem

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import com.aha.wealth.R
import java.math.BigDecimal

/**
 * A read-only amount: masked while amounts are hidden (F-009 H3), read as "Số tiền đã ẩn". [entered] is for an amount
 * being typed, or worked out from what is typed, in a form or sheet: it always shows the number (H6).
 */
@Composable
fun MoneyText(
    amount: BigDecimal,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    entered: Boolean = false,
) {
    val hidden = !entered && LocalAmountVisibility.current == AmountVisibility.HIDDEN
    val hiddenDescription = stringResource(R.string.amount_hidden)
    Text(
        text = if (hidden) MaskedAmount.TEXT else MoneyFormatter.formatVnd(amount),
        modifier = if (hidden) modifier.semantics { contentDescription = hiddenDescription } else modifier,
        style = style.copy(fontFeatureSettings = "tnum"),
    )
}

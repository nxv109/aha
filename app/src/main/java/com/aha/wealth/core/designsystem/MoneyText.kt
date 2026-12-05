package com.aha.wealth.core.designsystem

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import java.math.BigDecimal

@Composable
fun MoneyText(
    amount: BigDecimal,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
) {
    Text(
        text = MoneyFormatter.formatVnd(amount),
        modifier = modifier,
        style = style.copy(fontFeatureSettings = "tnum"),
    )
}

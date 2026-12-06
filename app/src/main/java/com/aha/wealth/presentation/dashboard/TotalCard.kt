package com.aha.wealth.presentation.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.core.designsystem.AmountHero
import com.aha.wealth.core.designsystem.AmountVisibility
import com.aha.wealth.core.designsystem.LocalAmountVisibility
import com.aha.wealth.core.designsystem.MoneyText
import com.aha.wealth.core.designsystem.rememberMoneyFormatter
import com.aha.wealth.domain.dashboard.Dashboard
import com.aha.wealth.domain.dashboard.TotalChange
import com.aha.wealth.presentation.asset.AssetFormat
import java.math.BigDecimal

/**
 * D1, D7 and D2: "Tổng tài sản", the total, its change since the latest quick update and the date of the newest current
 * valuation. The whole card is one button that opens the assets (Q5); it reads as one node.
 */
@Composable
internal fun TotalCard(
    dashboard: Dashboard,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(AhaRadius.card),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(AhaSpace.cardPadding),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.xs),
        ) {
            Text(
                text = stringResource(R.string.dashboard_total),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            MoneyText(amount = dashboard.total, style = AmountHero)
            dashboard.change?.let { ChangeLine(it) }
            dashboard.lastValuationDate?.let {
                Text(
                    text = stringResource(R.string.dashboard_updated, AssetFormat.date(it)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * D7: "▲ +5.000.000 ₫ (+1,6%)" in the gain colour or "▼ −…" in the loss colour, then "so với trước lần cập nhật nhanh
 * dd/MM/yyyy"; the arrow and sign carry the meaning as well as the colour. One text, so it reads and wraps as one line.
 */
@Composable
private fun ChangeLine(change: TotalChange) {
    val day = AssetFormat.date(change.quickUpdateDate)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val sign = change.amount.signum()
    if (sign == 0) {
        Text(
            text = stringResource(R.string.dashboard_change_none, day),
            style = MaterialTheme.typography.bodyMedium,
            color = muted,
        )
        return
    }
    val colors = AhaTheme.extendedColors
    // F-009 H5: while amounts are hidden only the arrow and the percent stay.
    val money = rememberMoneyFormatter().takeIf { LocalAmountVisibility.current == AmountVisibility.VISIBLE }
    val amountColor = if (sign > 0) colors.gain else colors.loss
    val since = stringResource(R.string.dashboard_change_since, day)
    Text(
        text =
            buildAnnotatedString {
                withStyle(SpanStyle(color = amountColor, fontWeight = FontWeight.SemiBold)) {
                    append(changeAmountText(change, money))
                }
                withStyle(SpanStyle(color = muted)) { append(" $since") }
            },
        style = MaterialTheme.typography.bodyMedium,
    )
}

/**
 * "▲ +5.000.000 ₫ (+1,6%)", "▼ −80.000.000 ₫ (−25,8%)", without the percent when there is none. While amounts are
 * hidden ([money] is null) only the arrow and the signed percent stay: "▲ +1,6%", or "▲" alone (F-009 H5).
 */
internal fun changeAmountText(
    change: TotalChange,
    money: ((BigDecimal) -> String)?,
): String {
    val rising = change.amount.signum() > 0
    val arrow = if (rising) RISE else FALL
    val sign = if (rising) "+" else MINUS
    val percent = change.percent?.let { "$sign${AssetFormat.percent(it.abs())}%" }
    val amount = money?.let { "$sign${it(change.amount.abs())}" }
    return when {
        amount == null -> listOfNotNull(arrow, percent).joinToString(" ")
        percent == null -> "$arrow $amount"
        else -> "$arrow $amount ($percent)"
    }
}

private const val RISE = "▲"
private const val FALL = "▼"
private const val MINUS = "\u2212"

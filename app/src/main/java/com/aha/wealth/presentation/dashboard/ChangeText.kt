package com.aha.wealth.presentation.dashboard

import com.aha.wealth.presentation.asset.AssetFormat
import java.math.BigDecimal

/**
 * A change of a total, for D7 (F-007) and the history card (F-010): "▲ +5.000.000 ₫ (+1,6%)",
 * "▼ −80.000.000 ₫ (−25,8%)", without the percent when there is none. While amounts are hidden ([money] is null) only
 * the arrow and the signed percent stay: "▲ +1,6%", or "▲" alone (F-009 H5). A change of 0 is the caller's to word.
 */
internal fun changeAmountText(
    amount: BigDecimal,
    percent: BigDecimal?,
    money: ((BigDecimal) -> String)?,
): String {
    val rising = amount.signum() > 0
    val arrow = if (rising) RISE else FALL
    val sign = if (rising) "+" else MINUS
    val percentText = percent?.let { "$sign${AssetFormat.percent(it.abs())}%" }
    val amountText = money?.let { "$sign${it(amount.abs())}" }
    return when {
        amountText == null -> listOfNotNull(arrow, percentText).joinToString(" ")
        percentText == null -> "$arrow $amountText"
        else -> "$arrow $amountText ($percentText)"
    }
}

private const val RISE = "▲"
private const val FALL = "▼"
private const val MINUS = "\u2212"

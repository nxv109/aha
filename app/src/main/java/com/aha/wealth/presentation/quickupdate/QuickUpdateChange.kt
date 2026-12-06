package com.aha.wealth.presentation.quickupdate

import com.aha.wealth.domain.quickupdate.RowChange
import com.aha.wealth.presentation.asset.AssetFormat
import java.math.BigDecimal

/** Which theme color the change line of a row takes (U11). */
internal enum class ChangeTone { GAIN, LOSS, WARNING, NEUTRAL }

internal fun RowChange.tone(): ChangeTone =
    when {
        isBigJump -> ChangeTone.WARNING
        amount.signum() > 0 -> ChangeTone.GAIN
        amount.signum() < 0 -> ChangeTone.LOSS
        else -> ChangeTone.NEUTRAL
    }

/**
 * "▲ +1.000.000 ₫ · +0,5%" / "▼ −… · −…%", without the percent when there is none; null when nothing changed. With no
 * [format] (amounts hidden) only the arrow and the percent stay: "▲ +0,5%", or "▲" alone (F-009 H5).
 */
internal fun RowChange.text(format: ((BigDecimal) -> String)?): String? {
    if (amount.signum() == 0) return null
    val arrow = if (amount.signum() > 0) RISE else FALL
    val money = format?.let { signed(amount) + it(amount.abs()) }
    val percentText = percent?.let { signed(it) + AssetFormat.percent(it.abs()) + "%" }
    val parts = listOfNotNull(money, percentText)
    return if (parts.isEmpty()) arrow else "$arrow ${parts.joinToString(" · ")}"
}

private fun signed(value: BigDecimal): String = if (value.signum() < 0) MINUS else "+"

private const val RISE = "▲"
private const val FALL = "▼"
private const val MINUS = "−"

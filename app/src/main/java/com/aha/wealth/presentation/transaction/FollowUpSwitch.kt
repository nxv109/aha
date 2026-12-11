package com.aha.wealth.presentation.transaction

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.rememberEnteredMoneyFormatter
import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.transaction.FollowUpValuation
import com.aha.wealth.presentation.asset.AssetFormat
import com.aha.wealth.presentation.asset.labelRes

/** T7's four suggestions (F-013 rev 3), worded from what was just typed (H6). */
@Composable
internal fun FollowUpSwitch(
    followUp: FollowUpValuation,
    unit: AssetUnit?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val money = rememberEnteredMoneyFormatter()
    val date = AssetFormat.date(followUp.date)
    val unitName = unit?.let { stringResource(it.labelRes) }.orEmpty()
    val replaces = followUp.replaces
    val (label, hint) =
        when (followUp) {
            is FollowUpValuation.Quantity -> {
                val quantity = AssetFormat.quantity(followUp.quantity)
                val price = money(followUp.unitPrice)
                val sum = money(followUp.value)
                if (replaces == null) {
                    stringResource(R.string.transaction_preview_quantity, quantity, unitName) to
                        stringResource(R.string.transaction_preview_quantity_hint, date, quantity, price, sum)
                } else {
                    val held = replaces.quantity?.let(AssetFormat::quantity).orEmpty()
                    stringResource(R.string.transaction_preview_backfill_quantity) to
                        stringResource(
                            R.string.transaction_preview_backfill_quantity_hint,
                            date,
                            held,
                            unitName,
                            quantity,
                            price,
                            sum,
                        )
                }
            }

            is FollowUpValuation.Value -> {
                if (replaces == null) {
                    stringResource(R.string.transaction_preview_value, money(followUp.value)) to
                        stringResource(R.string.transaction_preview_value_hint, date)
                } else {
                    stringResource(R.string.transaction_preview_backfill_value) to
                        stringResource(
                            R.string.transaction_preview_backfill_value_hint,
                            date,
                            money(replaces.value),
                            money(followUp.value),
                        )
                }
            }
        }
    SwitchLine(label, hint, checked, onCheckedChange)
}

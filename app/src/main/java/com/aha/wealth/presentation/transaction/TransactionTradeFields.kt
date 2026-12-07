package com.aha.wealth.presentation.transaction

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.core.designsystem.rememberEnteredMoneyFormatter
import com.aha.wealth.domain.asset.DecimalInput
import com.aha.wealth.domain.transaction.CashFlow
import com.aha.wealth.domain.transaction.TransactionError
import com.aha.wealth.domain.transaction.TransactionRules
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.presentation.asset.AssetFormat
import com.aha.wealth.presentation.asset.form.AssetTextField
import com.aha.wealth.presentation.asset.form.FieldLabel
import com.aha.wealth.presentation.asset.form.NumericInput
import com.aha.wealth.presentation.asset.labelRes

/** Mua / Bán: quantity, price, fee, the worked sum, the selling warning and the cash-flow switch. */
@Composable
internal fun TradeFields(
    state: RecordTransactionState,
    actions: RecordTransactionActions,
) {
    val draft = state.draft
    val asset = checkNotNull(state.asset).asset
    val unit = asset.unit?.let { stringResource(it.labelRes) }.orEmpty()
    AssetTextField(
        value = draft.quantity,
        onValueChange = actions.onQuantityChange,
        label = stringResource(R.string.transaction_quantity, unit),
        error = state.errors.message(TransactionField.QUANTITY),
        numeric = NumericInput.QUANTITY,
    )
    state.oversold?.let { held ->
        Text(
            text = stringResource(R.string.transaction_oversold, AssetFormat.quantity(held), unit),
            style = MaterialTheme.typography.bodySmall,
            color = AhaTheme.extendedColors.warning,
        )
    }
    AssetTextField(
        value = draft.unitPrice,
        onValueChange = actions.onUnitPriceChange,
        label =
            if (asset.categoryId == "fund") {
                stringResource(R.string.asset_form_unit_price_fund)
            } else {
                stringResource(R.string.asset_form_unit_price, unit)
            },
        error = state.errors.message(TransactionField.PRICE),
        numeric = NumericInput.AMOUNT,
    )
    AssetTextField(
        value = draft.fee,
        onValueChange = actions.onFeeChange,
        label = stringResource(R.string.transaction_fee),
        placeholder = "0",
        error = state.errors.message(TransactionField.FEE),
        numeric = NumericInput.AMOUNT,
    )
    TradeSum(state)
    val buying = draft.type == TransactionType.BUY
    SwitchLine(
        label = stringResource(if (buying) R.string.transaction_external_buy else R.string.transaction_external_sell),
        hint =
            stringResource(
                if (buying) R.string.transaction_external_buy_hint else R.string.transaction_external_sell_hint,
            ),
        checked = draft.externalMoney,
        onCheckedChange = actions.onExternalMoneyChange,
    )
}

/** "{q} × {p} + phí {f} = {tổng}" once the numbers are valid; H6: typed here, so never hidden. */
@Composable
private fun TradeSum(state: RecordTransactionState) {
    val total = state.amount ?: return
    val draft = state.draft
    val money = rememberEnteredMoneyFormatter()
    val formula =
        if (draft.type == TransactionType.BUY) R.string.transaction_buy_formula else R.string.transaction_sell_formula
    Text(
        text =
            stringResource(
                formula,
                AssetFormat.quantity(checkNotNull(DecimalInput.parse(draft.quantity))),
                money(checkNotNull(DecimalInput.parse(draft.unitPrice))),
                money(DecimalInput.parse(draft.fee) ?: java.math.BigDecimal.ZERO),
                money(total),
            ),
        style = MaterialTheme.typography.titleMedium,
    )
}

@Composable
internal fun SwitchLine(
    label: String,
    hint: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AhaSpace.md),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AhaSpace.xxs)) {
            Text(text = label, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

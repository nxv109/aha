package com.aha.wealth.presentation.asset.detail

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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.core.designsystem.MoneyText
import com.aha.wealth.core.designsystem.rememberEnteredMoneyFormatter
import com.aha.wealth.core.designsystem.rememberMoneyFormatter
import com.aha.wealth.domain.asset.DecimalInput
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.presentation.asset.AssetFormat
import com.aha.wealth.presentation.asset.form.AssetField
import com.aha.wealth.presentation.asset.form.AssetTextField
import com.aha.wealth.presentation.asset.form.DateField
import com.aha.wealth.presentation.asset.form.FieldLabel
import com.aha.wealth.presentation.asset.form.NumericInput
import com.aha.wealth.presentation.asset.form.amountLabelRes
import com.aha.wealth.presentation.asset.form.messageFor
import com.aha.wealth.presentation.asset.labelRes
import java.math.BigDecimal

@Composable
internal fun ValuationNumberFields(
    state: ValuationSheetState,
    actions: ValuationSheetActions,
) {
    val draft = state.draft
    if (state.method == ValuationMethod.QUANTITY_PRICE) {
        val unitLabel = state.unit?.let { stringResource(it.labelRes) }.orEmpty()
        AssetTextField(
            value = draft.quantity,
            onValueChange = actions.onQuantityChange,
            label = stringResource(R.string.asset_form_quantity),
            error = state.errors.messageFor(AssetField.QUANTITY),
            numeric = NumericInput.QUANTITY,
            suffix = unitLabel,
        )
        AssetTextField(
            value = draft.unitPrice,
            onValueChange = actions.onUnitPriceChange,
            label =
                if (state.categoryId == "fund") {
                    stringResource(R.string.asset_form_unit_price_fund)
                } else {
                    stringResource(R.string.asset_form_unit_price, unitLabel)
                },
            error = state.errors.messageFor(AssetField.PRICE),
            numeric = NumericInput.AMOUNT,
        )
    } else {
        AssetTextField(
            value = draft.amount,
            onValueChange = actions.onAmountChange,
            label = stringResource(amountLabelRes(state.categoryId)),
            error = state.errors.messageFor(AssetField.AMOUNT),
            numeric = NumericInput.AMOUNT,
        )
    }
}

/** The date field and, when that day already has a valuation, the note that saving replaces it (V2). */
@Composable
internal fun ValuationDateLine(
    state: ValuationSheetState,
    onPickDate: () -> Unit,
) {
    DateField(state.draft.date, state.errors.messageFor(AssetField.DATE), onPickDate)
    state.replacedValue?.let {
        Text(
            text = stringResource(R.string.valuation_replaces, rememberMoneyFormatter()(it)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** "Giá trị mới", its change from the compared value, and the V5 warning. */
@Composable
internal fun NewValueBox(state: ValuationSheetState) {
    val value = state.newValue
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(AhaRadius.card),
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        Column(
            modifier = Modifier.padding(AhaSpace.cardPadding),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.xxs),
        ) {
            FieldLabel(stringResource(R.string.valuation_new_value))
            if (value == null) {
                val missing =
                    if (state.method == ValuationMethod.QUANTITY_PRICE) {
                        R.string.asset_form_value_missing
                    } else {
                        R.string.valuation_amount_missing
                    }
                Text(
                    text = stringResource(missing),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                NewValueLine(state, value)
                ChangeLine(checkNotNull(state.change), sinceEdit = state.isEdit)
            }
        }
    }
    state.bigJump?.let {
        Text(
            text =
                stringResource(
                    if (state.isEdit) R.string.valuation_big_jump_edit else R.string.valuation_big_jump,
                    signed(it),
                ),
            style = MaterialTheme.typography.bodySmall,
            color = AhaTheme.extendedColors.warning,
        )
    }
}

@Composable
private fun NewValueLine(
    state: ValuationSheetState,
    value: BigDecimal,
) {
    if (state.method == ValuationMethod.QUANTITY_PRICE) {
        // H6: worked out from what is typed in this sheet, so never hidden.
        val money = rememberEnteredMoneyFormatter()
        Text(
            text =
                stringResource(
                    R.string.valuation_formula,
                    AssetFormat.quantity(checkNotNull(DecimalInput.parse(state.draft.quantity))),
                    money(checkNotNull(DecimalInput.parse(state.draft.unitPrice))),
                    money(value),
                ),
            style = MaterialTheme.typography.titleMedium,
        )
    } else {
        MoneyText(amount = value, style = MaterialTheme.typography.titleLarge, entered = true)
    }
}

/** The signed change from the compared value; an edit says it is "so với trước khi sửa" (S9). */
@Composable
private fun ChangeLine(
    change: BigDecimal,
    sinceEdit: Boolean,
) {
    val colors = AhaTheme.extendedColors
    val money = rememberEnteredMoneyFormatter()
    val (amount, color) =
        when (change.signum()) {
            1 -> "+" + money(change) to colors.gain
            -1 -> money(change) to colors.loss
            else -> null to MaterialTheme.colorScheme.onSurfaceVariant
        }
    val text =
        when {
            amount == null -> stringResource(R.string.valuation_unchanged)
            sinceEdit -> stringResource(R.string.valuation_change_since_edit, amount)
            else -> amount
        }
    Text(text = text, style = MaterialTheme.typography.bodyMedium, color = color)
}

private fun signed(percent: Int): String = if (percent > 0) "+$percent" else percent.toString()

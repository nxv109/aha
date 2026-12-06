package com.aha.wealth.presentation.quickupdate

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.core.designsystem.AmountVisibility
import com.aha.wealth.core.designsystem.LocalAmountVisibility
import com.aha.wealth.core.designsystem.rememberEnteredMoneyFormatter
import com.aha.wealth.core.designsystem.rememberMoneyFormatter
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.quickupdate.RowChange
import com.aha.wealth.domain.quickupdate.RowEntry
import com.aha.wealth.presentation.asset.AssetFormat
import com.aha.wealth.presentation.asset.form.AmountVisualTransformation
import com.aha.wealth.presentation.asset.form.AssetField
import com.aha.wealth.presentation.asset.form.AssetTextField
import com.aha.wealth.presentation.asset.form.NumericInput
import com.aha.wealth.presentation.asset.form.amountLabelRes
import com.aha.wealth.presentation.asset.labelRes
import java.math.BigDecimal
import java.math.RoundingMode

/** U5, U6: the number fields of a row; the hint in each field is the number of the current valuation. */
@Composable
internal fun RowNumberFields(
    state: QuickUpdateRowState,
    focus: FieldFocus,
    actions: QuickUpdateActions,
) {
    val asset = state.row.asset
    val current = state.row.current
    val typed = state.entry as? RowEntry.Edited
    if (asset.valuationMethod == ValuationMethod.QUANTITY_PRICE) {
        val unit = asset.unit?.let { stringResource(it.labelRes) }.orEmpty()
        NumberField(
            key = FieldKey(asset.id, 0),
            focus = focus,
            value = typed?.first.orEmpty(),
            onValueChange = { actions.onQuantityChange(asset.id, it) },
            label = stringResource(R.string.quick_update_quantity, unit),
            error = state.errors.quickUpdateMessageFor(AssetField.QUANTITY),
            hint = current.quantity?.let(AssetFormat::quantity),
            numeric = NumericInput.QUANTITY,
        )
        NumberField(
            key = FieldKey(asset.id, 1),
            focus = focus,
            value = typed?.second.orEmpty(),
            onValueChange = { actions.onPriceChange(asset.id, it) },
            error = state.errors.quickUpdateMessageFor(AssetField.PRICE),
            label =
                if (asset.categoryId == "fund") {
                    stringResource(R.string.asset_form_unit_price_fund)
                } else {
                    stringResource(R.string.asset_form_unit_price, unit)
                },
            hint = current.unitPrice?.let(::grouped),
            numeric = NumericInput.AMOUNT,
        )
    } else {
        NumberField(
            key = FieldKey(asset.id, 0),
            focus = focus,
            value = typed?.first.orEmpty(),
            onValueChange = { actions.onAmountChange(asset.id, it) },
            error = state.errors.quickUpdateMessageFor(AssetField.AMOUNT),
            label = stringResource(amountLabelRes(asset.categoryId)),
            hint = grouped(current.value),
            numeric = NumericInput.AMOUNT,
        )
    }
}

@Composable
private fun NumberField(
    key: FieldKey,
    focus: FieldFocus,
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    error: String?,
    hint: String?,
    numeric: NumericInput,
) {
    AssetTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        error = error,
        placeholder = hint,
        numeric = numeric,
        imeAction = focus.imeAction(key),
        onImeAction = { focus.next(key) },
        modifier = Modifier.focusRequester(focus.requester(key)),
    )
}

/** "= {giá trị mới}" of a quantity × price row, then its change (U11). */
@Composable
internal fun RowResult(state: QuickUpdateRowState) {
    val newValue = state.newValue
    if (state.row.asset.valuationMethod == ValuationMethod.QUANTITY_PRICE && newValue != null) {
        Text(
            text = stringResource(R.string.quick_update_new_value, rememberEnteredMoneyFormatter()(newValue)),
            style = MaterialTheme.typography.titleSmall,
        )
    }
    state.change?.let { ChangeLine(it) }
}

/**
 * A row's change, worked out from what is typed, so its amount always shows (F-009 H6). The result screen passes
 * [entered] false: there the amount follows the hide setting and only the percent stays while hidden (H5).
 */
@Composable
internal fun ChangeLine(
    change: RowChange,
    entered: Boolean = true,
) {
    val enteredMoney = rememberEnteredMoneyFormatter()
    val shownMoney = rememberMoneyFormatter().takeIf { LocalAmountVisibility.current == AmountVisibility.VISIBLE }
    Text(
        text = change.text(if (entered) enteredMoney else shownMoney) ?: stringResource(R.string.valuation_unchanged),
        style = MaterialTheme.typography.bodyMedium,
        color = toneColor(change.tone()),
    )
}

@Composable
private fun toneColor(tone: ChangeTone): Color {
    val colors = AhaTheme.extendedColors
    return when (tone) {
        ChangeTone.GAIN -> colors.gain
        ChangeTone.LOSS -> colors.loss
        ChangeTone.WARNING -> colors.warning
        ChangeTone.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}

/** A whole-đồng number with dots between groups of three, as typed numbers show. */
private fun grouped(amount: BigDecimal): String =
    AmountVisualTransformation.group(amount.setScale(0, RoundingMode.HALF_UP).toPlainString())

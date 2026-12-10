package com.aha.wealth.presentation.asset.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import com.aha.wealth.core.designsystem.MoneyText
import com.aha.wealth.core.designsystem.rememberEnteredMoneyFormatter
import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.asset.DecimalInput
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.presentation.asset.AssetFormat
import com.aha.wealth.presentation.asset.labelRes

@Composable
internal fun MethodSelector(
    method: ValuationMethod,
    onMethodChange: (ValuationMethod) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.xs), modifier = Modifier.padding(top = AhaSpace.sm)) {
        FieldLabel(stringResource(R.string.asset_form_method))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            ValuationMethod.entries.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = option == method,
                    onClick = { onMethodChange(option) },
                    shape = SegmentedButtonDefaults.itemShape(index, ValuationMethod.entries.size),
                ) { Text(stringResource(option.labelRes)) }
            }
        }
    }
}

@Composable
internal fun QuantityPriceFields(
    state: AssetFormUiState,
    actions: AssetFormActions,
) {
    val draft = state.draft
    val unitLabel = draft.unit?.let { stringResource(it.labelRes) }.orEmpty()
    AssetTextField(
        value = draft.quantity,
        onValueChange = actions.onQuantityChange,
        label = stringResource(R.string.asset_form_quantity),
        error = state.errors.messageFor(AssetField.QUANTITY),
        numeric = NumericInput.QUANTITY,
        suffix = unitLabel.takeIf { state.units.size == 1 },
        modifier = Modifier.padding(top = AhaSpace.sm),
    )
    if (state.units.size > 1) UnitChips(state.units, draft.unit, actions.onUnitChange)
    AssetTextField(
        value = draft.unitPrice,
        onValueChange = actions.onUnitPriceChange,
        label =
            if (state.categoryId == "fund") {
                stringResource(R.string.asset_form_current_unit_price_fund)
            } else {
                stringResource(R.string.asset_form_current_unit_price, unitLabel)
            },
        error = state.errors.messageFor(AssetField.PRICE),
        hint = stringResource(R.string.asset_form_current_unit_price_hint),
        numeric = NumericInput.AMOUNT,
    )
    CurrentValueBox(state, unitLabel)
}

@Composable
internal fun UnitChips(
    units: List<AssetUnit>,
    selected: AssetUnit?,
    onSelect: (AssetUnit) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.xs)) {
        FieldLabel(stringResource(R.string.asset_form_unit))
        Row(horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm)) {
            units.forEach { unit ->
                FilterChip(
                    selected = unit == selected,
                    onClick = { onSelect(unit) },
                    label = { Text(stringResource(unit.labelRes)) },
                )
            }
        }
    }
}

@Composable
private fun CurrentValueBox(
    state: AssetFormUiState,
    unitLabel: String,
) {
    val value = state.currentValue
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(AhaRadius.card),
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        Column(
            modifier = Modifier.padding(AhaSpace.cardPadding),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.xxs),
        ) {
            FieldLabel(stringResource(R.string.asset_form_current_value))
            if (value == null) {
                Text(
                    text = stringResource(R.string.asset_form_value_missing),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    text =
                        stringResource(
                            R.string.asset_form_value_formula,
                            AssetFormat.quantity(checkNotNull(DecimalInput.parse(state.draft.quantity))),
                            unitLabel,
                            rememberEnteredMoneyFormatter()(checkNotNull(DecimalInput.parse(state.draft.unitPrice))),
                        ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                MoneyText(amount = value, style = MaterialTheme.typography.titleLarge, entered = true)
            }
        }
    }
}

@Composable
internal fun FieldLabel(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

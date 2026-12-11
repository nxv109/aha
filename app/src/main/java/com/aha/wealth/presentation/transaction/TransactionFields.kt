package com.aha.wealth.presentation.transaction

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.aha.wealth.core.designsystem.AhaChoiceChip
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

@Composable
internal fun TypeChips(
    state: RecordTransactionState,
    onSelect: (TransactionType) -> Unit,
) {
    if (state.types.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.xs)) {
        FieldLabel(stringResource(R.string.transaction_type))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.sm),
            modifier = Modifier.selectableGroup(),
        ) {
            state.types.forEach { type ->
                AhaChoiceChip(
                    selected = type == state.draft.type,
                    onClick = { onSelect(type) },
                    label = stringResource(type.labelRes),
                )
            }
        }
        ErrorLine(state.errors, TransactionField.TYPE)
    }
}

/** A read-only field that opens a picker: the asset from S0, the transfer's target. */
@Composable
internal fun PickerField(
    label: String,
    value: String,
    error: String?,
    onClick: (() -> Unit)?,
) {
    val interactions = remember { MutableInteractionSource() }
    LaunchedEffect(interactions, onClick) {
        interactions.interactions.collect { if (it is PressInteraction.Release) onClick?.invoke() }
    }
    OutlinedTextField(
        value = value,
        onValueChange = {},
        readOnly = true,
        label = { Text(label) },
        isError = error != null,
        singleLine = true,
        shape = RoundedCornerShape(AhaRadius.input),
        interactionSource = interactions,
        supportingText = error?.let { { Text(it) } },
        modifier = Modifier.fillMaxWidth().semantics { if (error != null) error(error) },
    )
}

/** Every other type: the amount, and for a transfer its target and how T5 counts it. */
@Composable
internal fun AmountFields(
    state: RecordTransactionState,
    actions: RecordTransactionActions,
) {
    if (state.draft.type == TransactionType.TRANSFER) {
        PickerField(
            label = stringResource(R.string.transaction_target),
            value = state.target?.name.orEmpty(),
            error = state.errors.message(TransactionField.TARGET),
            onClick = actions.onPickTarget,
        )
    }
    AssetTextField(
        value = state.draft.amount,
        onValueChange = actions.onAmountChange,
        label =
            stringResource(
                if (state.draft.type ==
                    TransactionType.FEE
                ) {
                    R.string.transaction_fee_amount
                } else {
                    R.string.transaction_amount
                },
            ),
        error = state.errors.message(TransactionField.AMOUNT),
        numeric = NumericInput.AMOUNT,
    )
    state.transferFlow?.let { flow ->
        val line =
            when (flow) {
                CashFlow.IN -> R.string.transaction_transfer_in
                CashFlow.OUT -> R.string.transaction_transfer_out
                CashFlow.NONE -> R.string.transaction_transfer_none
            }
        HintLine(stringResource(line))
    }
}

/** "Giá vốn: {cũ} → {mới}", or the sentence for an asset without cost basis (T6). */
@Composable
internal fun CostLine(state: RecordTransactionState) {
    val money = rememberEnteredMoneyFormatter()
    state.costChange?.let { (old, new) ->
        HintLine(stringResource(R.string.transaction_cost_change, money(old), money(new)))
    }
    if (state.showsNoCostBasis) HintLine(stringResource(R.string.transaction_cost_none))
}

@Composable
internal fun NoteField(
    state: RecordTransactionState,
    onNoteChange: (String) -> Unit,
) {
    AssetTextField(
        value = state.draft.note,
        onValueChange = onNoteChange,
        label = stringResource(R.string.transaction_note),
        placeholder = stringResource(R.string.transaction_note_hint),
        error = state.errors.message(TransactionField.NOTE),
        maxCount = TransactionRules.NOTE_MAX_LENGTH,
        singleLine = false,
    )
}

@Composable
internal fun HintLine(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
internal fun ErrorLine(
    errors: Set<TransactionError>,
    field: TransactionField,
) {
    errors.message(field)?.let {
        Text(text = it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
}

@Composable
internal fun Set<TransactionError>.message(field: TransactionField): String? =
    messageFor(field)?.let { stringResource(it) }

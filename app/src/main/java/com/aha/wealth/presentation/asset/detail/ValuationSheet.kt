package com.aha.wealth.presentation.asset.detail

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AmountKeypadHost
import com.aha.wealth.core.designsystem.commitAmountsThen
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.presentation.asset.AssetFormat
import com.aha.wealth.presentation.asset.form.DiscardDialog
import com.aha.wealth.presentation.asset.form.ValuationDatePicker
import java.time.LocalDate

class ValuationSheetActions(
    val onQuantityChange: (String) -> Unit,
    val onUnitPriceChange: (String) -> Unit,
    val onAmountChange: (String) -> Unit,
    val onDateChange: (LocalDate) -> Unit,
    val onSave: () -> Unit,
    val onRequestClose: () -> Unit,
    val onConfirmDiscard: () -> Unit,
    val onDismissDiscard: () -> Unit,
    val onDelete: () -> Unit,
    val onConfirmDelete: () -> Unit,
    val onDismissDelete: () -> Unit,
)

/** S8 / S9 in a bottom sheet. Swiping it away or tapping outside with typed changes asks "Bỏ thay đổi?" first. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ValuationSheet(
    state: ValuationSheetState,
    actions: ValuationSheetActions,
) {
    val dirty by rememberUpdatedState(state.isDirty)
    val sheetState =
        rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = { target ->
                val keep = target == SheetValue.Hidden && dirty
                if (keep) actions.onRequestClose()
                !keep
            },
        )
    ModalBottomSheet(
        onDismissRequest = actions.onRequestClose,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = AhaRadius.bottomSheet, topEnd = AhaRadius.bottomSheet),
    ) {
        ValuationSheetContent(state, actions, Modifier.imePadding())
    }
}

@Composable
fun ValuationSheetContent(
    state: ValuationSheetState,
    actions: ValuationSheetActions,
    modifier: Modifier = Modifier,
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    AmountKeypadHost(modifier) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = AhaSpace.screenPadding, end = AhaSpace.screenPadding, bottom = AhaSpace.lg),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.sm),
        ) {
            Text(
                text = stringResource(sheetTitle(state)),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            ValuationNumberFields(state, actions)
            ValuationDateLine(state) { picking = true }
            NewValueBox(state)
            Button(
                onClick = commitAmountsThen(actions.onSave),
                modifier = Modifier.fillMaxWidth().padding(top = AhaSpace.sm),
            ) {
                Text(stringResource(saveLabel(state)))
            }
            // V4: the only valuation of an asset cannot be deleted.
            if (state.isEdit && state.canDelete) {
                TextButton(
                    onClick = actions.onDelete,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.valuation_delete))
                }
            }
        }
    }
    if (picking) {
        ValuationDatePicker(
            date = state.draft.date,
            today = state.today,
            onPick = actions.onDateChange,
            onDismiss = { picking = false },
        )
    }
    if (state.showDiscard) DiscardDialog(actions.onConfirmDiscard, actions.onDismissDiscard)
    if (state.confirmDelete) {
        ConfirmDialog(
            title = stringResource(R.string.valuation_delete_confirm_title, AssetFormat.date(state.initial.date)),
            text = { Text(stringResource(R.string.valuation_delete_confirm_text)) },
            confirmLabel = stringResource(R.string.valuation_delete_confirm),
            onConfirm = actions.onConfirmDelete,
            onDismiss = actions.onDismissDelete,
        )
    }
}

@StringRes
private fun sheetTitle(state: ValuationSheetState): Int =
    when {
        state.isEdit -> R.string.valuation_edit_title
        state.method == ValuationMethod.QUANTITY_PRICE -> R.string.valuation_update_price
        else -> R.string.valuation_update_value
    }

@StringRes
private fun saveLabel(state: ValuationSheetState): Int =
    when {
        state.isEdit -> R.string.valuation_save_edit
        state.method == ValuationMethod.QUANTITY_PRICE -> R.string.valuation_save_price
        else -> R.string.valuation_save_value
    }

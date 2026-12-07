package com.aha.wealth.presentation.transaction

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTopAppBar
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.presentation.asset.form.DateField
import com.aha.wealth.presentation.asset.form.DiscardDialog
import com.aha.wealth.presentation.asset.form.ValuationDatePicker
import java.time.LocalDate

data class RecordTransactionActions(
    val onPickAsset: () -> Unit = {},
    val onPickTarget: () -> Unit = {},
    val onTypeChange: (TransactionType) -> Unit = {},
    val onDateChange: (LocalDate) -> Unit = {},
    val onQuantityChange: (String) -> Unit = {},
    val onUnitPriceChange: (String) -> Unit = {},
    val onFeeChange: (String) -> Unit = {},
    val onAmountChange: (String) -> Unit = {},
    val onExternalMoneyChange: (Boolean) -> Unit = {},
    val onNoteChange: (String) -> Unit = {},
    val onSave: () -> Unit = {},
    val onClose: () -> Unit = {},
    val onConfirmDiscard: () -> Unit = {},
    val onDismissDiscard: () -> Unit = {},
)

@Composable
fun RecordTransactionRoute(
    onSaved: (TransactionSaved) -> Unit,
    onExit: () -> Unit,
    viewModel: RecordTransactionViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.saved) { state.saved?.let(onSaved) }
    LaunchedEffect(state.exitRequested) { if (state.exitRequested) onExit() }
    RecordTransactionScreen(
        state = state,
        actions =
            RecordTransactionActions(
                onPickTarget = {},
                onTypeChange = viewModel::onTypeChange,
                onDateChange = viewModel::onDateChange,
                onQuantityChange = viewModel::onQuantityChange,
                onUnitPriceChange = viewModel::onUnitPriceChange,
                onFeeChange = viewModel::onFeeChange,
                onAmountChange = viewModel::onAmountChange,
                onExternalMoneyChange = viewModel::onExternalMoneyChange,
                onNoteChange = viewModel::onNoteChange,
                onSave = viewModel::save,
                onClose = viewModel::requestClose,
                onConfirmDiscard = viewModel::confirmDiscard,
                onDismissDiscard = viewModel::dismissDiscard,
            ),
    )
}

/** TX-S1: one transaction of one asset. A log entry only; it never changes a valuation (D-1). */
@Composable
fun RecordTransactionScreen(
    state: RecordTransactionState,
    actions: RecordTransactionActions,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = actions.onClose)
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AhaTopAppBar(
                title =
                    stringResource(
                        if (state.isEdit) R.string.transaction_edit_title else R.string.transaction_new_title,
                    ),
                onBack = actions.onClose,
                navigationIcon = Icons.Filled.Close,
                navigationLabel = stringResource(R.string.navigate_close),
            )
        },
    ) { padding ->
        if (state.loading) return@Scaffold
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(start = AhaSpace.screenPadding, end = AhaSpace.screenPadding, bottom = AhaSpace.lg),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.sm),
        ) {
            PickerField(
                label = stringResource(R.string.transaction_asset),
                value =
                    state.asset
                        ?.asset
                        ?.name
                        .orEmpty(),
                error = state.errors.message(TransactionField.ASSET),
                onClick = actions.onPickAsset.takeUnless { state.assetLocked },
            )
            TypeChips(state, actions.onTypeChange)
            DateField(
                date = state.draft.date,
                error = state.errors.message(TransactionField.DATE),
                onClick = { pickingDate = true },
                label = stringResource(R.string.transaction_date),
                hint = null,
            )
            when (state.draft.type) {
                null -> Unit
                TransactionType.BUY, TransactionType.SELL -> TradeFields(state, actions)
                else -> AmountFields(state, actions)
            }
            CostLine(state)
            NoteField(state, actions.onNoteChange)
            Text(
                text = stringResource(R.string.transaction_footer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = actions.onSave,
                enabled = !state.saving,
                modifier = Modifier.fillMaxWidth().padding(top = AhaSpace.sm).heightIn(min = AhaSize.buttonHeight),
            ) { Text(stringResource(R.string.transaction_save)) }
        }
    }
    if (pickingDate) {
        ValuationDatePicker(
            date = state.draft.date,
            today = state.today,
            onPick = actions.onDateChange,
            onDismiss = { pickingDate = false },
        )
    }
    if (state.showDiscard) DiscardDialog(actions.onConfirmDiscard, actions.onDismissDiscard)
}

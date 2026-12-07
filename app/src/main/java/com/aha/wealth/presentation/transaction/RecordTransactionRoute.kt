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

@Composable
fun RecordTransactionRoute(
    onSaved: (TransactionSaved) -> Unit,
    onExit: () -> Unit,
    viewModel: RecordTransactionViewModel = hiltViewModel(),
    pickerViewModel: AssetPickerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val tracked by pickerViewModel.tracked.collectAsStateWithLifecycle()
    var picking by rememberSaveable { mutableStateOf<Picking?>(null) }
    LaunchedEffect(state.saved) { state.saved?.let(onSaved) }
    LaunchedEffect(state.exitRequested) { if (state.exitRequested) onExit() }
    RecordTransactionScreen(
        state = state,
        actions =
            RecordTransactionActions(
                onPickAsset = { picking = Picking.ASSET },
                onPickTarget = { picking = Picking.TARGET },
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
    when (picking) {
        Picking.ASSET -> {
            AssetPickerSheet(
                title = stringResource(R.string.transaction_asset_picker_title),
                items = tracked,
                onPick = {
                    viewModel.onAssetPicked(it)
                    picking = null
                },
                onDismiss = { picking = null },
            )
        }

        Picking.TARGET -> {
            AssetPickerSheet(
                title = stringResource(R.string.transaction_target),
                items = transferTargets(tracked, state.asset?.asset?.id),
                onPick = {
                    viewModel.onTargetPicked(it)
                    picking = null
                },
                onDismiss = { picking = null },
            )
        }

        null -> {
            Unit
        }
    }
}

/** Which of TX-S1's sheets is open. */
private enum class Picking { ASSET, TARGET }

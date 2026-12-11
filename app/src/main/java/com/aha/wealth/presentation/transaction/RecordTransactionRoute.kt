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
    onExit: () -> Unit,
    onRecordAnother: () -> Unit,
    viewModel: RecordTransactionViewModel = hiltViewModel(),
    pickerViewModel: AssetPickerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val tracked by pickerViewModel.tracked.collectAsStateWithLifecycle()
    var pickingTarget by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.saved) { if (state.saved?.edited == true) onExit() }
    LaunchedEffect(state.exitRequested) { if (state.exitRequested) onExit() }
    val saved = state.saved
    if (saved != null && !saved.edited) {
        RecordedStep(saved, fromAsset = state.assetLocked, onDone = onExit, onAnother = onRecordAnother)
        return
    }
    if (state.step == RecordStep.PREVIEW) {
        PreviewStep(state, viewModel::back, viewModel::onApplyFollowUpChange, onRecord = viewModel::save)
        return
    }
    if (state.step == RecordStep.CHOOSE) {
        ChooseAssetStep(items = tracked, onPick = viewModel::onAssetPicked, onClose = viewModel::back)
        if (state.showDiscard) DiscardDialog(viewModel::confirmDiscard, viewModel::dismissDiscard)
        return
    }
    RecordTransactionScreen(
        state = state,
        actions =
            RecordTransactionActions(
                onChangeAsset = viewModel::changeAsset,
                onPickTarget = { pickingTarget = true },
                onTypeChange = viewModel::onTypeChange,
                onDateChange = viewModel::onDateChange,
                onQuantityChange = viewModel::onQuantityChange,
                onUnitPriceChange = viewModel::onUnitPriceChange,
                onFeeChange = viewModel::onFeeChange,
                onAmountChange = viewModel::onAmountChange,
                onExternalMoneyChange = viewModel::onExternalMoneyChange,
                onNoteChange = viewModel::onNoteChange,
                onSave = viewModel::save,
                onPreview = viewModel::preview,
                onBack = viewModel::back,
                onConfirmDiscard = viewModel::confirmDiscard,
                onDismissDiscard = viewModel::dismissDiscard,
            ),
    )
    if (pickingTarget) {
        AssetPickerSheet(
            title = stringResource(R.string.transaction_target),
            items = transferTargets(tracked, state.asset?.asset?.id),
            onPick = {
                viewModel.onTargetPicked(it)
                pickingTarget = false
            },
            onDismiss = { pickingTarget = false },
        )
    }
}

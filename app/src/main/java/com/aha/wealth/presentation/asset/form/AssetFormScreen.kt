package com.aha.wealth.presentation.asset.form

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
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
import com.aha.wealth.core.designsystem.AhaStepScaffold
import com.aha.wealth.core.designsystem.AmountKeypadHost
import com.aha.wealth.core.designsystem.StepProgress
import com.aha.wealth.core.designsystem.commitAmountsThen

@Composable
fun AssetFormRoute(
    onExit: () -> Unit,
    onOverview: () -> Unit,
    onAddAnother: () -> Unit,
    onLeave: () -> Unit,
    onAddPlatform: () -> Unit = {},
    pickedPlatformId: String? = null,
    onPickedPlatformHandled: () -> Unit = {},
    viewModel: AssetFormViewModel = hiltViewModel(),
) {
    val state = viewModel.collectDraftState(onSaved = {}, onExit, pickedPlatformId, onPickedPlatformHandled)
    if (state.savedAssetId != null) {
        AddAssetDone(state, onOverview, onAddAnother, onLeave)
        return
    }
    if (state.step == AddAssetStep.GOALS) {
        AddAssetGoals(
            state = state,
            actions =
                GoalStepActions(
                    onBack = viewModel::back,
                    onToggle = viewModel::toggleGoal,
                    onPercentChange = viewModel::onGoalPercentChange,
                    onSkip = viewModel::skipGoals,
                    onContinue = viewModel::next,
                ),
        )
        return
    }
    if (state.step == AddAssetStep.REVIEW) {
        AddAssetReview(state, onBack = viewModel::back, onSave = viewModel::save)
        return
    }
    AssetFormScreen(
        state = state,
        actions =
            AssetFormActions(
                onNameChange = viewModel::onNameChange,
                onCategoryChange = {},
                onPlatformChange = viewModel::onPlatformChange,
                onAddPlatform = onAddPlatform,
                onMethodChange = viewModel::onMethodChange,
                onUnitChange = viewModel::onUnitChange,
                onQuantityChange = viewModel::onQuantityChange,
                onUnitPriceChange = viewModel::onUnitPriceChange,
                onTotalValueChange = viewModel::onTotalValueChange,
                onDateChange = viewModel::onDateChange,
                onCostBasisChange = viewModel::onCostBasisChange,
                onNoteChange = viewModel::onNoteChange,
                onToggleMore = viewModel::toggleMore,
                onSave = viewModel::next,
                onBack = viewModel::back,
                onConfirmDiscard = viewModel::confirmDiscard,
                onDismissDiscard = viewModel::dismissDiscard,
                onUseValueAsCostBasis = viewModel::useValueAsCostBasis,
            ),
    )
}

@Composable
fun AssetEditRoute(
    onSaved: (assetId: String) -> Unit,
    onExit: () -> Unit,
    onAddPlatform: () -> Unit = {},
    pickedPlatformId: String? = null,
    onPickedPlatformHandled: () -> Unit = {},
    viewModel: AssetEditViewModel = hiltViewModel(),
) {
    val state = viewModel.collectDraftState(onSaved, onExit, pickedPlatformId, onPickedPlatformHandled)
    AssetFormScreen(
        state = state,
        actions =
            AssetFormActions(
                onNameChange = viewModel::onNameChange,
                onCategoryChange = viewModel::onCategoryChange,
                onPlatformChange = viewModel::onPlatformChange,
                onAddPlatform = onAddPlatform,
                onMethodChange = {},
                onUnitChange = viewModel::onUnitChange,
                onQuantityChange = {},
                onUnitPriceChange = {},
                onTotalValueChange = {},
                onDateChange = {},
                onCostBasisChange = viewModel::onCostBasisChange,
                onNoteChange = viewModel::onNoteChange,
                onToggleMore = viewModel::toggleMore,
                onSave = viewModel::save,
                onBack = viewModel::requestExit,
                onConfirmDiscard = viewModel::confirmDiscard,
                onDismissDiscard = viewModel::dismissDiscard,
            ),
    )
}

/** The state of either form, with the effects both share: hand-back of a new platform, saved, leaving. */
@Composable
private fun AssetDraftViewModel.collectDraftState(
    onSaved: (assetId: String) -> Unit,
    onExit: () -> Unit,
    pickedPlatformId: String?,
    onPickedPlatformHandled: () -> Unit,
): AssetFormUiState {
    val state by uiState.collectAsStateWithLifecycle()
    LaunchedEffect(pickedPlatformId) {
        pickedPlatformId?.let {
            onPlatformCreated(it)
            onPickedPlatformHandled()
        }
    }
    LaunchedEffect(state.savedAssetId) { state.savedAssetId?.let(onSaved) }
    LaunchedEffect(state.exitRequested) { if (state.exitRequested) onExit() }
    return state
}

@Composable
fun AssetFormScreen(
    state: AssetFormUiState,
    actions: AssetFormActions,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = actions.onBack)
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    AmountKeypadHost(modifier.fillMaxSize()) {
        AhaStepScaffold(
            title = stringResource(if (state.isEdit) R.string.asset_edit_title else R.string.asset_add_details_title),
            onNavigate = actions.onBack,
            progress = if (state.isEdit) null else StepProgress(stringResource(R.string.asset_add_step, 2), 2, 4),
            bottomBar = {
                Button(
                    onClick = commitAmountsThen(actions.onSave),
                    enabled = !state.isSaving,
                    modifier = Modifier.fillMaxWidth().heightIn(min = AhaSize.buttonHeight),
                ) { Text(stringResource(if (state.isEdit) R.string.asset_form_save else R.string.asset_add_continue)) }
            },
        ) { padding ->
            if (!state.isLoading) {
                AssetFormBody(state, actions, onPickDate = { pickingDate = true }, Modifier.padding(padding))
            }
        }
    }
    if (pickingDate) {
        ValuationDatePicker(
            date = state.draft.valuationDate,
            today = state.today,
            onPick = actions.onDateChange,
            onDismiss = { pickingDate = false },
        )
    }
    if (state.showDiscardDialog) DiscardDialog(actions.onConfirmDiscard, actions.onDismissDiscard)
}

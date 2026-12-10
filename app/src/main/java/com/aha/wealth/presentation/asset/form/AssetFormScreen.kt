package com.aha.wealth.presentation.asset.form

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
import com.aha.wealth.core.designsystem.AmountKeypadHost
import com.aha.wealth.core.designsystem.commitAmountsThen
import com.aha.wealth.domain.asset.AssetValidation
import com.aha.wealth.domain.asset.ValuationMethod

@Composable
fun AssetFormRoute(
    onSaved: (assetId: String) -> Unit,
    onExit: () -> Unit,
    onAddPlatform: () -> Unit = {},
    pickedPlatformId: String? = null,
    onPickedPlatformHandled: () -> Unit = {},
    viewModel: AssetFormViewModel = hiltViewModel(),
) {
    val state = viewModel.collectDraftState(onSaved, onExit, pickedPlatformId, onPickedPlatformHandled)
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
                onSave = viewModel::save,
                onBack = viewModel::requestExit,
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
    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AhaTopAppBar(
                title = stringResource(if (state.isEdit) R.string.asset_edit_title else R.string.asset_add),
                onBack = actions.onBack,
            )
        },
    ) { padding ->
        if (state.isLoading) return@Scaffold
        val draft = state.draft
        AmountKeypadHost(Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(start = AhaSpace.screenPadding, end = AhaSpace.screenPadding, bottom = AhaSpace.lg),
                verticalArrangement = Arrangement.spacedBy(AhaSpace.xs),
            ) {
                if (state.categories.size > 1) {
                    CategoryChooser(state.category, state.categories, actions.onCategoryChange)
                } else {
                    CategoryLine(state.category, Modifier.padding(bottom = AhaSpace.sm))
                }
                state.errors.messageFor(AssetField.CATEGORY)?.let {
                    Text(text = it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                AssetTextField(
                    value = draft.name,
                    onValueChange = actions.onNameChange,
                    label = stringResource(R.string.asset_form_name),
                    placeholder = stringResource(namePlaceholderRes(state.category)),
                    error = state.errors.messageFor(AssetField.NAME),
                    maxCount = AssetValidation.NAME_MAX_LENGTH,
                )
                PlatformChips(
                    platforms = state.platforms,
                    selectedId = draft.platformId,
                    onSelect = actions.onPlatformChange,
                    onAddPlatform = actions.onAddPlatform,
                    error = state.errors.messageFor(AssetField.PLATFORM),
                )
                if (state.isEdit) {
                    EditValuationFields(state, actions)
                } else {
                    if (state.canChangeMethod) MethodSelector(draft.valuationMethod, actions.onMethodChange)
                    if (draft.valuationMethod == ValuationMethod.QUANTITY_PRICE) {
                        QuantityPriceFields(state, actions)
                    } else {
                        AssetTextField(
                            value = draft.totalValue,
                            onValueChange = actions.onTotalValueChange,
                            label = stringResource(amountLabelRes(state.categoryId)),
                            error = state.errors.messageFor(AssetField.AMOUNT),
                            numeric = NumericInput.AMOUNT,
                            modifier = Modifier.padding(top = AhaSpace.sm),
                        )
                    }
                    if (state.asksForCostBasis) CostBasisSection(state, actions)
                    DateField(
                        draft.valuationDate,
                        state.errors.messageFor(AssetField.DATE),
                        onClick = { pickingDate = true },
                    )
                }
                MoreSection(state, actions)
                Button(
                    onClick = commitAmountsThen(actions.onSave),
                    enabled = !state.isSaving,
                    modifier = Modifier.fillMaxWidth().padding(top = AhaSpace.lg).heightIn(min = AhaSize.buttonHeight),
                ) { Text(stringResource(R.string.asset_form_save)) }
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

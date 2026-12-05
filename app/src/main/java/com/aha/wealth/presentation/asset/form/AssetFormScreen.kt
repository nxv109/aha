package com.aha.wealth.presentation.asset.form

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTopAppBar
import com.aha.wealth.domain.asset.AssetValidation
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.presentation.asset.categoryColor
import com.aha.wealth.presentation.asset.categoryLabelRes

class AssetFormActions(
    val onNameChange: (String) -> Unit,
    val onPlatformChange: (String) -> Unit,
    val onTotalValueChange: (String) -> Unit,
    val onDateChange: (java.time.LocalDate) -> Unit,
    val onCostBasisChange: (String) -> Unit,
    val onNoteChange: (String) -> Unit,
    val onToggleMore: () -> Unit,
    val onSave: () -> Unit,
    val onBack: () -> Unit,
    val onConfirmDiscard: () -> Unit,
    val onDismissDiscard: () -> Unit,
)

@Composable
fun AssetFormRoute(
    onSaved: (assetId: String) -> Unit,
    onExit: () -> Unit,
    viewModel: AssetFormViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.savedAssetId) { state.savedAssetId?.let(onSaved) }
    LaunchedEffect(state.exitRequested) { if (state.exitRequested) onExit() }
    AssetFormScreen(
        state = state,
        actions =
            AssetFormActions(
                onNameChange = viewModel::onNameChange,
                onPlatformChange = viewModel::onPlatformChange,
                onTotalValueChange = viewModel::onTotalValueChange,
                onDateChange = viewModel::onDateChange,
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
        topBar = { AhaTopAppBar(title = stringResource(R.string.asset_add), onBack = actions.onBack) },
    ) { padding ->
        if (state.isLoading) return@Scaffold
        val draft = state.draft
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(start = AhaSpace.screenPadding, end = AhaSpace.screenPadding, bottom = AhaSpace.lg),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.xs),
        ) {
            CategoryLine(state.categoryId)
            AssetTextField(
                value = draft.name,
                onValueChange = actions.onNameChange,
                label = stringResource(R.string.asset_form_name),
                placeholder = stringResource(namePlaceholderRes(state.categoryId)),
                error = state.errors.messageFor(AssetField.NAME),
                maxCount = AssetValidation.NAME_MAX_LENGTH,
            )
            PlatformChips(
                platforms = state.platforms,
                selectedId = draft.platformId,
                onSelect = actions.onPlatformChange,
                error = state.errors.messageFor(AssetField.PLATFORM),
            )
            if (draft.valuationMethod == ValuationMethod.TOTAL_VALUE) {
                AssetTextField(
                    value = draft.totalValue,
                    onValueChange = actions.onTotalValueChange,
                    label = stringResource(amountLabelRes(state.categoryId)),
                    error = state.errors.messageFor(AssetField.AMOUNT),
                    amount = true,
                    modifier = Modifier.padding(top = AhaSpace.sm),
                )
            }
            DateField(draft.valuationDate, state.errors.messageFor(AssetField.DATE), onClick = { pickingDate = true })
            MoreSection(state, actions)
            Button(
                onClick = actions.onSave,
                enabled = !state.isSaving,
                modifier = Modifier.fillMaxWidth().padding(top = AhaSpace.lg).heightIn(min = AhaSize.buttonHeight),
            ) { Text(stringResource(R.string.asset_form_save)) }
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
    if (state.showDiscardDialog) DiscardDialog(actions)
}

@Composable
private fun CategoryLine(categoryId: String) {
    val prefix = stringResource(R.string.asset_form_category)
    val name = stringResource(categoryLabelRes(categoryId))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm),
        modifier = Modifier.padding(bottom = AhaSpace.sm),
    ) {
        Box(Modifier.size(AhaSize.iconSm / 2).background(categoryColor(categoryId), CircleShape))
        Text(
            text =
                buildAnnotatedString {
                    append("$prefix ")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(name) }
                },
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun MoreSection(
    state: AssetFormUiState,
    actions: AssetFormActions,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = AhaSize.touchTarget)
                .clickable(role = Role.Button, onClick = actions.onToggleMore),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.asset_form_more),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(1f),
        )
        Icon(
            if (state.moreExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
            contentDescription = null,
        )
    }
    if (state.moreExpanded) {
        AssetTextField(
            value = state.draft.costBasis,
            onValueChange = actions.onCostBasisChange,
            label = stringResource(R.string.asset_form_cost_basis),
            placeholder = stringResource(R.string.asset_form_cost_basis_hint),
            error = state.errors.messageFor(AssetField.COST_BASIS),
            amount = true,
        )
        AssetTextField(
            value = state.draft.note,
            onValueChange = actions.onNoteChange,
            label = stringResource(R.string.asset_form_note),
            error = state.errors.messageFor(AssetField.NOTE),
            maxCount = AssetValidation.NOTE_MAX_LENGTH,
            singleLine = false,
        )
    }
}

@Composable
private fun DiscardDialog(actions: AssetFormActions) {
    AlertDialog(
        onDismissRequest = actions.onDismissDiscard,
        title = { Text(stringResource(R.string.discard_changes_title)) },
        confirmButton = {
            TextButton(onClick = actions.onConfirmDiscard) { Text(stringResource(R.string.discard_changes_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = actions.onDismissDiscard) {
                Text(stringResource(R.string.discard_changes_keep_editing))
            }
        },
    )
}

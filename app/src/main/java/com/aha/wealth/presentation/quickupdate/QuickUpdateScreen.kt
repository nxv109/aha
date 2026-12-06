package com.aha.wealth.presentation.quickupdate

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTopAppBar
import com.aha.wealth.presentation.asset.AssetFormat
import com.aha.wealth.presentation.asset.form.ValuationDatePicker
import java.time.LocalDate

class QuickUpdateActions(
    val onClose: () -> Unit,
    val onAddAsset: () -> Unit,
    val onAmountChange: (assetId: String, text: String) -> Unit = { _, _ -> },
    val onQuantityChange: (assetId: String, text: String) -> Unit = { _, _ -> },
    val onPriceChange: (assetId: String, text: String) -> Unit = { _, _ -> },
    val onToggleUnchanged: (assetId: String) -> Unit = {},
    val onMarkRestUnchanged: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onDateChange: (LocalDate) -> Unit = {},
)

@Composable
fun QuickUpdateRoute(
    onClose: () -> Unit,
    onAddAsset: () -> Unit,
    viewModel: QuickUpdateViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    QuickUpdateScreen(
        state,
        QuickUpdateActions(
            onClose = onClose,
            onAddAsset = onAddAsset,
            onAmountChange = viewModel::onAmountChange,
            onQuantityChange = viewModel::onQuantityChange,
            onPriceChange = viewModel::onPriceChange,
            onToggleUnchanged = viewModel::onToggleUnchanged,
            onMarkRestUnchanged = viewModel::onMarkRestUnchanged,
            onSave = viewModel::save,
            onDateChange = viewModel::onDateChange,
        ),
    )
}

@Composable
fun QuickUpdateScreen(
    state: QuickUpdateUiState,
    actions: QuickUpdateActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        AhaTopAppBar(
            title = stringResource(R.string.quick_update_title),
            onBack = actions.onClose,
            navigationIcon = Icons.Filled.Close,
            navigationLabel = stringResource(R.string.navigate_close),
        )
        when (state) {
            QuickUpdateUiState.Loading -> Unit
            QuickUpdateUiState.Empty -> EmptyQuickUpdate(actions.onAddAsset)
            is QuickUpdateUiState.Editing -> QuickUpdateList(state, actions)
            is QuickUpdateUiState.Saved -> SavedSummary(state.summary, actions.onClose)
        }
    }
}

@Composable
private fun QuickUpdateList(
    state: QuickUpdateUiState.Editing,
    actions: QuickUpdateActions,
) {
    val requesters = remember { mutableMapOf<FieldKey, FocusRequester>() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focus =
        FieldFocus(state.fieldOrder(), requesters) {
            keyboard?.hide()
            focusManager.clearFocus()
        }
    LaunchedEffect(state.errorFocusRequest) {
        if (state.errorFocusRequest > 0) state.firstErrorField()?.let { focus.requester(it).requestFocus() }
    }
    Column(modifier = Modifier.fillMaxSize()) {
        // A plain scrolling column keeps every field composed, so "Tiếp" can reach a card off screen.
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(start = AhaSpace.screenPadding, end = AhaSpace.screenPadding, bottom = AhaSpace.lg),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.cardGap),
        ) {
            UpdateDateHeader(state, actions.onDateChange)
            state.cards.forEach { PlatformCard(it, focus, actions) }
            if (state.canMarkRest) {
                OutlinedButton(onClick = actions.onMarkRestUnchanged, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.quick_update_rest_unchanged))
                }
            }
        }
        SaveBar(state.progress.done, actions.onSave)
    }
}

/** U9: "Lưu (n)" stays at the bottom and is off while nothing is edited or unchanged. */
@Composable
private fun SaveBar(
    count: Int,
    onSave: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Button(
            onClick = onSave,
            enabled = count > 0,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AhaSpace.screenPadding, vertical = AhaSpace.md)
                    .height(AhaSize.buttonHeight),
        ) {
            Text(stringResource(R.string.quick_update_save, count))
        }
    }
}

@Composable
private fun UpdateDateHeader(
    state: QuickUpdateUiState.Editing,
    onDateChange: (LocalDate) -> Unit,
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    Column(modifier = Modifier.padding(vertical = AhaSpace.sm)) {
        Text(
            text = stringResource(R.string.quick_update_date, AssetFormat.date(state.date)),
            style = MaterialTheme.typography.titleMedium,
            modifier =
                Modifier.clickable(onClickLabel = stringResource(R.string.quick_update_pick_date)) {
                    picking = true
                },
        )
        Text(
            text = stringResource(R.string.quick_update_source),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(R.string.quick_update_progress, state.progress.done, state.progress.total),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(top = AhaSpace.sm),
        )
    }
    if (picking) {
        ValuationDatePicker(
            date = state.date,
            today = state.today,
            onPick = onDateChange,
            onDismiss = { picking = false },
        )
    }
}

@Composable
private fun EmptyQuickUpdate(onAddAsset: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = AhaSpace.xl),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.lg, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.quick_update_empty_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.quick_update_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onAddAsset) { Text(stringResource(R.string.asset_add)) }
    }
}

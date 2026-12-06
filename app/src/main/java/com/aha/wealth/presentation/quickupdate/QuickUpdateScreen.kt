package com.aha.wealth.presentation.quickupdate

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTopAppBar
import com.aha.wealth.presentation.asset.AssetFormat
import java.time.LocalDate

class QuickUpdateActions(
    val onClose: () -> Unit,
    val onAddAsset: () -> Unit,
)

@Composable
fun QuickUpdateRoute(
    onClose: () -> Unit,
    onAddAsset: () -> Unit,
    viewModel: QuickUpdateViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    QuickUpdateScreen(state, QuickUpdateActions(onClose = onClose, onAddAsset = onAddAsset))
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
            is QuickUpdateUiState.Editing -> QuickUpdateList(state)
        }
    }
}

@Composable
private fun QuickUpdateList(state: QuickUpdateUiState.Editing) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding =
            PaddingValues(start = AhaSpace.screenPadding, end = AhaSpace.screenPadding, bottom = AhaSpace.xxl),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.cardGap),
    ) {
        item(key = HEADER_KEY) { UpdateDateHeader(state.date) }
        items(state.cards, key = { it.platformId }) { PlatformCard(it) }
    }
}

@Composable
private fun UpdateDateHeader(date: LocalDate) {
    Column(modifier = Modifier.padding(vertical = AhaSpace.sm)) {
        Text(
            text = stringResource(R.string.quick_update_date, AssetFormat.date(date)),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = stringResource(R.string.quick_update_source),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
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

private const val HEADER_KEY = "header"

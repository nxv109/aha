package com.aha.wealth.presentation.platform.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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

@Composable
fun PlatformListRoute(
    onAddPlatform: () -> Unit,
    onOpenPlatform: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlatformListViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    PlatformListScreen(
        state = state,
        onAddPlatform = onAddPlatform,
        onToggleArchived = viewModel::toggleArchived,
        modifier = modifier,
        onOpenPlatform = onOpenPlatform,
    )
}

@Composable
fun PlatformListScreen(
    state: PlatformListUiState,
    onAddPlatform: () -> Unit,
    onToggleArchived: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenPlatform: (String) -> Unit = {},
) {
    Box(modifier = modifier.fillMaxSize()) {
        when {
            state.isLoading -> {
                Unit
            }

            state.isEmpty -> {
                EmptyPlatforms(onAddPlatform = onAddPlatform)
            }

            else -> {
                PlatformList(
                    state = state,
                    onAddPlatform = onAddPlatform,
                    onToggleArchived = onToggleArchived,
                    onOpenPlatform = onOpenPlatform,
                )
            }
        }
    }
}

@Composable
private fun PlatformList(
    state: PlatformListUiState,
    onAddPlatform: () -> Unit,
    onToggleArchived: () -> Unit,
    onOpenPlatform: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = AhaSpace.md, bottom = AhaSpace.lg),
    ) {
        item(key = INTRO_KEY) {
            Text(
                text = stringResource(R.string.platform_list_intro),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = AhaSpace.md),
            )
        }
        itemsIndexed(state.active, key = { _, item -> item.platform.id }) { index, item ->
            GroupedRow(index, state.active.size) {
                PlatformRow(item, onClick = { onOpenPlatform(item.platform.id) })
            }
        }
        item(key = ADD_BUTTON_KEY) {
            DashedAddButton(
                text = stringResource(R.string.platform_add),
                onClick = onAddPlatform,
                modifier = Modifier.padding(vertical = AhaSpace.md),
            )
        }
        if (state.archived.isNotEmpty()) {
            item(key = ARCHIVED_HEADER_KEY) {
                ArchivedHeader(
                    count = state.archived.size,
                    expanded = state.archivedExpanded,
                    onToggle = onToggleArchived,
                )
            }
            if (state.archivedExpanded) {
                itemsIndexed(state.archived, key = { _, item -> item.platform.id }) { index, item ->
                    GroupedRow(index, state.archived.size) {
                        PlatformRow(item, onClick = { onOpenPlatform(item.platform.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyPlatforms(onAddPlatform: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = AhaSpace.xl),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.lg, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.platform_list_empty),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onAddPlatform) { Text(stringResource(R.string.platform_add)) }
    }
}

private const val ARCHIVED_HEADER_KEY = "archived-header"
private const val INTRO_KEY = "intro"
private const val ADD_BUTTON_KEY = "add-button"

package com.aha.wealth.presentation.platform.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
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
import com.aha.wealth.core.designsystem.AhaSize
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
                PlatformList(state = state, onToggleArchived = onToggleArchived, onOpenPlatform = onOpenPlatform)
                FloatingActionButton(
                    onClick = onAddPlatform,
                    modifier = Modifier.align(Alignment.BottomEnd),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.platform_add))
                }
            }
        }
    }
}

@Composable
private fun PlatformList(
    state: PlatformListUiState,
    onToggleArchived: () -> Unit,
    onOpenPlatform: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = AhaSpace.sm, bottom = AhaSize.fab + AhaSpace.lg),
    ) {
        items(state.active, key = { it.platform.id }) { PlatformRow(it, onClick = { onOpenPlatform(it.platform.id) }) }
        if (state.archived.isNotEmpty()) {
            item(key = ARCHIVED_HEADER_KEY) {
                ArchivedHeader(
                    count = state.archived.size,
                    expanded = state.archivedExpanded,
                    onToggle = onToggleArchived,
                )
            }
            if (state.archivedExpanded) {
                items(
                    state.archived,
                    key = { it.platform.id },
                ) { PlatformRow(it, onClick = { onOpenPlatform(it.platform.id) }) }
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

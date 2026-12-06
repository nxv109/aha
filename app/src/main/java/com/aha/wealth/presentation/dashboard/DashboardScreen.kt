package com.aha.wealth.presentation.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.presentation.stale.StaleSummaryBanner

@Composable
fun DashboardRoute(
    onAddAsset: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenCategory: (String) -> Unit = {},
    onOpenPlatform: (String) -> Unit = {},
    onOpenAssets: () -> Unit = {},
    onOpenQuickUpdate: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DashboardScreen(
        state = state,
        onAddAsset = onAddAsset,
        modifier = modifier,
        onOpenCategory = onOpenCategory,
        onOpenPlatform = onOpenPlatform,
        onOpenAssets = onOpenAssets,
        onOpenQuickUpdate = onOpenQuickUpdate,
        onOpenSettings = onOpenSettings,
        onSelectTab = viewModel::selectTab,
    )
}

/** S0 of F-007: the wordmark, then the total card, or the empty state when no asset is tracked. */
@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onAddAsset: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenCategory: (String) -> Unit = {},
    onSelectTab: (AllocationTab) -> Unit = {},
    onOpenPlatform: (String) -> Unit = {},
    onOpenAssets: () -> Unit = {},
    onOpenQuickUpdate: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
) {
    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Wordmark(onOpenSettings)
            when (state) {
                DashboardUiState.Loading -> {
                    Unit
                }

                is DashboardUiState.Empty -> {
                    DashboardEmpty(state.stoppedOnly, onAddAsset)
                }

                is DashboardUiState.Content -> {
                    DashboardContent(
                        state,
                        onSelectTab,
                        onOpenCategory,
                        onOpenPlatform,
                        onOpenAssets,
                        onOpenQuickUpdate,
                    )
                }
            }
        }
        if (state is DashboardUiState.Content) {
            FloatingActionButton(
                onClick = onAddAsset,
                modifier = Modifier.align(Alignment.BottomEnd).padding(AhaSpace.lg),
            ) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.asset_add))
            }
        }
    }
}

/** The wordmark, and the gear that opens the settings (F-019) at the end, in every state of S0. */
@Composable
private fun Wordmark(onOpenSettings: () -> Unit) {
    val accent = AhaTheme.extendedColors.accentText
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = AhaSize.touchTarget)
                .padding(start = AhaSpace.screenPadding, end = AhaSpace.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text =
                buildAnnotatedString {
                    append(stringResource(R.string.dashboard_wordmark))
                    withStyle(SpanStyle(color = accent)) { append(".") }
                },
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onOpenSettings) {
            Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings_title))
        }
    }
}

@Composable
private fun DashboardContent(
    state: DashboardUiState.Content,
    onSelectTab: (AllocationTab) -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenPlatform: (String) -> Unit,
    onOpenAssets: () -> Unit,
    onOpenQuickUpdate: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AhaSpace.screenPadding, vertical = AhaSpace.sm),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.cardGap),
    ) {
        TotalCard(state.dashboard, onClick = onOpenAssets)
        state.dashboard.stale?.let { StaleSummaryBanner(it, onClick = onOpenQuickUpdate) }
        AllocationCard(state.dashboard, state.tab, onSelectTab, onOpenCategory, onOpenPlatform)
        Spacer(Modifier.heightIn(min = AhaSize.fab + AhaSpace.xl))
    }
}

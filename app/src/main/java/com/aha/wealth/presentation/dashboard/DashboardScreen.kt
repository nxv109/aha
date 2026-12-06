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
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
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
import com.aha.wealth.core.designsystem.AmountVisibility
import com.aha.wealth.core.designsystem.LocalAmountVisibility
import com.aha.wealth.domain.history.HistoryPeriod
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
        onSelectPeriod = viewModel::selectPeriod,
        onHideAmounts = viewModel::setHideAmounts,
    )
}

/** S0 of F-007: the wordmark, then the total, history (F-010) and allocation cards, or the empty state. */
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
    onHideAmounts: (Boolean) -> Unit = {},
    onSelectPeriod: (HistoryPeriod) -> Unit = {},
) {
    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Wordmark(onOpenSettings, onHideAmounts)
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
                        onSelectPeriod,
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

/**
 * The wordmark, then the eye that hides or shows every amount (F-009) and the gear that opens the settings (F-019),
 * in every state of S0.
 */
@Composable
private fun Wordmark(
    onOpenSettings: () -> Unit,
    onHideAmounts: (Boolean) -> Unit,
) {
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
        HideAmountsButton(onHideAmounts)
        IconButton(onClick = onOpenSettings) {
            Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings_title))
        }
    }
}

/** Open eye "Ẩn số tiền" while amounts show, crossed eye "Hiện số tiền" while they are hidden; a toggle for TalkBack. */
@Composable
private fun HideAmountsButton(onHideAmounts: (Boolean) -> Unit) {
    val hidden = LocalAmountVisibility.current == AmountVisibility.HIDDEN
    IconToggleButton(checked = hidden, onCheckedChange = onHideAmounts) {
        Icon(
            painter = painterResource(if (hidden) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
            contentDescription =
                stringResource(if (hidden) R.string.dashboard_show_amounts else R.string.dashboard_hide_amounts),
        )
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
    onSelectPeriod: (HistoryPeriod) -> Unit,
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
        WealthHistoryCard(state.history, state.period, onSelectPeriod)
        AllocationCard(state.dashboard, state.tab, onSelectTab, onOpenCategory, onOpenPlatform)
        Spacer(Modifier.heightIn(min = AhaSize.fab + AhaSpace.xl))
    }
}

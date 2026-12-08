package com.aha.wealth.presentation.history.report

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.domain.report.ReportPeriod

data class ReportsActions(
    val onPeriodChange: (ReportPeriod) -> Unit = {},
    val onOpenAsset: (assetId: String) -> Unit = {},
)

@Composable
fun ReportsRoute(
    onOpenAsset: (assetId: String) -> Unit,
    viewModel: ReportsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ReportsSection(state, ReportsActions(onPeriodChange = viewModel::onPeriodChange, onOpenAsset = onOpenAsset))
}

/** H-S2: the "Báo cáo" section of the history tab, the management notice always first. */
@Composable
fun ReportsSection(
    state: ReportsUiState,
    actions: ReportsActions,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier.fillMaxSize().padding(horizontal = AhaSpace.screenPadding),
        contentPadding = PaddingValues(bottom = AhaSpace.lg),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.cardGap),
    ) {
        item { ManagementNotice() }
        state.cashFlow?.let { report -> item { CashFlowCard(report, actions.onPeriodChange) } }
        state.costValue?.let { report -> item { CostValueCard(report, actions.onOpenAsset) } }
    }
}

@Composable
private fun ManagementNotice() {
    Row(horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm)) {
        Icon(
            Icons.Outlined.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(AhaSize.iconSm),
        )
        Text(
            stringResource(R.string.report_notice),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

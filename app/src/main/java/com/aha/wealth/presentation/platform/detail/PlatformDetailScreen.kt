package com.aha.wealth.presentation.platform.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTopAppBar
import com.aha.wealth.core.designsystem.AmountLarge
import com.aha.wealth.core.designsystem.MoneyText
import com.aha.wealth.domain.asset.AssetOverview
import com.aha.wealth.domain.platform.PlatformListItem
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.presentation.asset.list.AssetRow
import com.aha.wealth.presentation.asset.list.StoppedHeader
import com.aha.wealth.presentation.platform.icon
import com.aha.wealth.presentation.platform.labelRes

@Composable
fun PlatformDetailRoute(
    onBack: () -> Unit,
    onEdit: (platformId: String) -> Unit,
    onOpenAsset: (assetId: String) -> Unit,
    viewModel: PlatformDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val dialog by viewModel.dialog.collectAsStateWithLifecycle()
    val exitRequested by viewModel.exitRequested.collectAsStateWithLifecycle()
    val stoppedExpanded by viewModel.stoppedExpanded.collectAsStateWithLifecycle()
    LaunchedEffect(exitRequested) { if (exitRequested) onBack() }
    PlatformDetailScreen(
        state = state,
        dialog = dialog,
        stoppedExpanded = stoppedExpanded,
        actions =
            PlatformDetailActions(
                onBack = onBack,
                onEdit = onEdit,
                onArchive = viewModel::requestArchive,
                onRestore = viewModel::restore,
                onDelete = viewModel::requestDelete,
                onConfirmArchive = viewModel::confirmArchive,
                onConfirmDelete = viewModel::confirmDelete,
                onDismissDialog = viewModel::dismissDialog,
                onOpenAsset = onOpenAsset,
                onToggleStopped = viewModel::toggleStopped,
            ),
    )
}

class PlatformDetailActions(
    val onBack: () -> Unit,
    val onEdit: (platformId: String) -> Unit,
    val onArchive: () -> Unit,
    val onRestore: () -> Unit,
    val onDelete: () -> Unit,
    val onConfirmArchive: () -> Unit,
    val onConfirmDelete: () -> Unit,
    val onDismissDialog: () -> Unit,
    val onOpenAsset: (assetId: String) -> Unit,
    val onToggleStopped: () -> Unit,
)

@Composable
fun PlatformDetailScreen(
    state: PlatformDetailUiState,
    dialog: PlatformDetailDialog?,
    actions: PlatformDetailActions,
    modifier: Modifier = Modifier,
    stoppedExpanded: Boolean = false,
) {
    val onBack = actions.onBack
    Column(modifier = modifier.fillMaxSize()) {
        when (state) {
            PlatformDetailUiState.Loading -> {
                AhaTopAppBar(title = "", onBack = onBack)
            }

            PlatformDetailUiState.Missing -> {
                AhaTopAppBar(title = "", onBack = onBack)
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.platform_error_not_found),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            is PlatformDetailUiState.Loaded -> {
                val platform = state.detail.item.platform
                AhaTopAppBar(
                    title = platform.name,
                    onBack = onBack,
                    actions = { PlatformDetailMenu(state.detail, actions) },
                )
                if (platform.status == PlatformStatus.ARCHIVED) ArchivedBanner()
                PlatformDetailContent(state.detail.item, state.assets, stoppedExpanded, actions)
                PlatformDetailDialogHost(dialog = dialog, platformName = platform.name, actions = actions)
            }
        }
    }
}

@Composable
private fun PlatformDetailContent(
    item: PlatformListItem,
    assets: AssetOverview?,
    stoppedExpanded: Boolean,
    actions: PlatformDetailActions,
) {
    val platform = item.platform
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AhaSpace.screenPadding),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.sectionGap),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.sm)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm),
            ) {
                Icon(
                    painterResource(platform.type.icon),
                    contentDescription = null,
                    modifier = Modifier.size(AhaSize.iconSm),
                )
                Text(
                    text = stringResource(platform.type.labelRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            platform.note?.let { Text(text = it, style = MaterialTheme.typography.bodyLarge) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.xs)) {
            SectionLabel(stringResource(R.string.platform_detail_total))
            MoneyText(amount = item.holdings.totalValue, style = AmountLarge)
        }
        Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.xs)) {
            SectionLabel(stringResource(R.string.platform_detail_assets))
            if (assets == null || assets.isEmpty) {
                Text(
                    text = stringResource(R.string.platform_detail_no_assets),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                PlatformAssets(assets, stoppedExpanded, actions)
            }
        }
    }
}

/** The tracked assets as rows like S4, then the stopped ones in a folded group. */
@Composable
private fun PlatformAssets(
    assets: AssetOverview,
    stoppedExpanded: Boolean,
    actions: PlatformDetailActions,
) {
    Column {
        assets.tracked.forEach { AssetRow(it, onClick = { actions.onOpenAsset(it.asset.id) }) }
        if (assets.stopped.isNotEmpty()) {
            StoppedHeader(assets.stopped.size, stoppedExpanded, actions.onToggleStopped)
            if (stoppedExpanded) assets.stopped.forEach { AssetRow(it, onClick = { actions.onOpenAsset(it.asset.id) }) }
        }
    }
}

@Composable
private fun ArchivedBanner() {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(
                    start = AhaSpace.screenPadding,
                    end = AhaSpace.screenPadding,
                    top = AhaSpace.sm,
                    bottom = AhaSpace.lg,
                ).semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.small,
    ) {
        Text(
            text = stringResource(R.string.platform_archived_banner),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = AhaSpace.md, vertical = AhaSpace.sm),
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text = text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

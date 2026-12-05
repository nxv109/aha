package com.aha.wealth.presentation.platform.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTopAppBar
import com.aha.wealth.core.designsystem.AmountLarge
import com.aha.wealth.core.designsystem.MoneyText
import com.aha.wealth.domain.platform.PlatformListItem
import com.aha.wealth.presentation.platform.icon
import com.aha.wealth.presentation.platform.labelRes

@Composable
fun PlatformDetailRoute(
    onBack: () -> Unit,
    onEdit: (platformId: String) -> Unit,
    viewModel: PlatformDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    PlatformDetailScreen(state = state, onBack = onBack, onEdit = onEdit)
}

@Composable
fun PlatformDetailScreen(
    state: PlatformDetailUiState,
    onBack: () -> Unit,
    onEdit: (platformId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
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
                AhaTopAppBar(
                    title = state.item.platform.name,
                    onBack = onBack,
                    actions = { DetailMenu(onEdit = { onEdit(state.item.platform.id) }) },
                )
                PlatformDetailContent(state.item)
            }
        }
    }
}

@Composable
private fun DetailMenu(onEdit: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.more_options))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.platform_edit)) },
                onClick = {
                    expanded = false
                    onEdit()
                },
            )
        }
    }
}

@Composable
private fun PlatformDetailContent(item: PlatformListItem) {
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
                Icon(platform.type.icon, contentDescription = null, modifier = Modifier.size(AhaSize.iconSm))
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
            if (item.holdings.assetCount == 0) {
                Text(
                    text = stringResource(R.string.platform_detail_no_assets),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text = text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

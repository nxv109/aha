package com.aha.wealth.presentation.asset.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.domain.asset.filter.AssetQuery
import com.aha.wealth.domain.asset.filter.AssetSort
import com.aha.wealth.domain.asset.filter.FilterOptions
import com.aha.wealth.domain.asset.filter.GoalFilter
import com.aha.wealth.domain.asset.filter.StatusFilter
import com.aha.wealth.domain.goal.Goal
import com.aha.wealth.domain.goal.GoalStatus

/** "Lọc và sắp xếp" of F-015: a chip applies at once to the list behind; "Xem N tài sản" only closes the sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetFilterSheet(
    state: AssetListUiState,
    viewModel: AssetListViewModel,
    onDismiss: () -> Unit,
) {
    val result = state.result ?: return
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = AhaRadius.bottomSheet, topEnd = AhaRadius.bottomSheet),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        AssetFilterContent(
            query = state.query,
            options = result.options,
            matchCount = result.filtered.count,
            onPlatform = viewModel::onPlatform,
            onGoal = viewModel::onGoal,
            onStatus = viewModel::onStatus,
            onSort = viewModel::onSort,
            onReset = viewModel::resetSheet,
            onShow = onDismiss,
            onClose = onDismiss,
        )
    }
}

@Composable
internal fun AssetFilterContent(
    query: AssetQuery,
    options: FilterOptions,
    matchCount: Int,
    onPlatform: (String?) -> Unit,
    onGoal: (GoalFilter) -> Unit,
    onStatus: (StatusFilter) -> Unit,
    onSort: (AssetSort) -> Unit,
    onReset: () -> Unit,
    onShow: () -> Unit,
    onClose: () -> Unit,
) {
    val all = stringResource(R.string.asset_chip_all)
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AhaSpace.screenPadding)
                .padding(bottom = AhaSpace.lg),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.lg),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.asset_filter_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            IconButton(onClick = onClose) {
                Icon(
                    painterResource(R.drawable.ic_close),
                    contentDescription = stringResource(R.string.asset_filter_close),
                )
            }
        }
        ChipGroup(stringResource(R.string.asset_filter_platform)) {
            Chip(all, query.platformId == null) { onPlatform(null) }
            options.platforms.forEach { Chip(it.name, query.platformId == it.id) { onPlatform(it.id) } }
        }
        if (options.goals.isNotEmpty()) {
            ChipGroup(stringResource(R.string.asset_filter_goal)) {
                Chip(all, query.goal == GoalFilter.All) { onGoal(GoalFilter.All) }
                options.goals.forEach { goal ->
                    val choice = GoalFilter.Goal(goal.id)
                    Chip(goalLabel(goal), query.goal == choice) { onGoal(choice) }
                }
                Chip(stringResource(R.string.asset_filter_unallocated), query.goal == GoalFilter.Unallocated) {
                    onGoal(GoalFilter.Unallocated)
                }
            }
        }
        ChipGroup(stringResource(R.string.asset_filter_status)) {
            Chip(stringResource(R.string.asset_filter_tracked), query.status == StatusFilter.TRACKED) {
                onStatus(StatusFilter.TRACKED)
            }
            Chip(stringResource(R.string.asset_filter_stopped), query.status == StatusFilter.STOPPED) {
                onStatus(StatusFilter.STOPPED)
            }
            Chip(all, query.status == StatusFilter.ALL) { onStatus(StatusFilter.ALL) }
        }
        ChipGroup(stringResource(R.string.asset_filter_sort)) {
            Chip(stringResource(R.string.asset_sort_value), query.sort == AssetSort.VALUE) { onSort(AssetSort.VALUE) }
            Chip(stringResource(R.string.asset_sort_name), query.sort == AssetSort.NAME) { onSort(AssetSort.NAME) }
            Chip(stringResource(R.string.asset_sort_oldest_update), query.sort == AssetSort.OLDEST_UPDATE) {
                onSort(AssetSort.OLDEST_UPDATE)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm)) {
            OutlinedButton(onClick = onReset, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.asset_filter_reset))
            }
            Button(onClick = onShow, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.asset_filter_show, matchCount))
            }
        }
    }
}

@Composable
private fun ChipGroup(
    title: String,
    chips: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.xs)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm)) { chips() }
    }
}

@Composable
private fun Chip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}

/** F9: a goal that is not active carries its status, as in M12 of F-011. */
@Composable
private fun goalLabel(goal: Goal): String =
    when (goal.status) {
        GoalStatus.ACTIVE -> goal.name
        GoalStatus.PAUSED -> stringResource(R.string.goal_label_paused, goal.name)
        GoalStatus.COMPLETED -> stringResource(R.string.goal_label_completed, goal.name)
    }

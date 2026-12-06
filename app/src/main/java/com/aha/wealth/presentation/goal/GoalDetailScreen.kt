package com.aha.wealth.presentation.goal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTopAppBar
import com.aha.wealth.domain.goal.GoalDetail
import com.aha.wealth.domain.goal.GoalStatus

data class GoalDetailActions(
    val onBack: () -> Unit = {},
    val onEdit: () -> Unit = {},
    val onPause: () -> Unit = {},
    val onComplete: () -> Unit = {},
    val onResume: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onConfirmDelete: () -> Unit = {},
    val onDismissDelete: () -> Unit = {},
    val onAllocate: () -> Unit = {},
    val onOpenAllocation: (String) -> Unit = {},
    val onMessageShown: () -> Unit = {},
)

@Composable
fun GoalDetailRoute(
    onBack: () -> Unit,
    onDeleted: (String) -> Unit,
    viewModel: GoalDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val deleted by viewModel.deletedName.collectAsStateWithLifecycle()
    val confirmingDelete by viewModel.confirmingDelete.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    // Deleted here: back with "Đã xoá mục tiêu {tên}"; gone otherwise (deleted elsewhere): back without a word.
    LaunchedEffect(state, deleted) {
        val name = deleted
        if (name != null) {
            onDeleted(name)
        } else if (state == GoalDetailUiState.Missing) {
            onBack()
        }
    }
    GoalDetailScreen(
        state = state,
        actions =
            GoalDetailActions(
                onBack = onBack,
                onPause = { viewModel.changeStatus(GoalStatus.PAUSED) },
                onComplete = { viewModel.changeStatus(GoalStatus.COMPLETED) },
                onResume = { viewModel.changeStatus(GoalStatus.ACTIVE) },
                onDelete = viewModel::requestDelete,
                onConfirmDelete = viewModel::confirmDelete,
                onDismissDelete = viewModel::dismissDelete,
                onMessageShown = viewModel::onMessageShown,
            ),
        confirmingDelete = confirmingDelete,
        message = message,
    )
}

/** G-S2: one goal. */
@Composable
fun GoalDetailScreen(
    state: GoalDetailUiState,
    actions: GoalDetailActions,
    confirmingDelete: Boolean = false,
    message: GoalDetailMessage? = null,
) {
    val snackbar = remember { SnackbarHostState() }
    val messageText = message?.let { stringResource(it.textRes, it.name) }
    LaunchedEffect(messageText) {
        if (messageText != null) {
            snackbar.showSnackbar(messageText)
            actions.onMessageShown()
        }
    }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            val detail = (state as? GoalDetailUiState.Loaded)?.detail
            AhaTopAppBar(
                title = "",
                onBack = actions.onBack,
                navigationLabel = stringResource(R.string.goal_detail_back),
                actions = { if (detail != null) GoalDetailMenu(detail.summary.goal.status, actions) },
            )
            if (detail != null) GoalDetailContent(detail, actions)
            if (detail != null && confirmingDelete) DeleteGoalDialog(detail.summary.goal.name, actions)
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}

private val GoalDetailMessage.textRes: Int
    get() =
        when (this) {
            is GoalDetailMessage.Paused -> R.string.goal_paused_message
            is GoalDetailMessage.Completed -> R.string.goal_completed_message
            is GoalDetailMessage.Resumed -> R.string.goal_resumed_message
        }

@Composable
private fun GoalDetailContent(
    detail: GoalDetail,
    actions: GoalDetailActions,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(
                rememberScrollState(),
            ).padding(horizontal = AhaSpace.screenPadding, vertical = AhaSpace.sm),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.sectionGap),
    ) {
        GoalStatusBanner(detail.summary.goal.status, actions.onResume)
        GoalProgressHeader(detail)
        if (detail.history.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.sm)) {
                SectionTitle(
                    stringResource(R.string.goal_history_title),
                    stringResource(R.string.goal_history_subtitle),
                )
                GoalHistoryChart(detail.history, detail.summary.goal.targetAmount)
                Text(
                    stringResource(R.string.goal_history_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        GoalAssetsSection(detail, actions.onOpenAllocation, actions.onAllocate)
        Text(
            stringResource(R.string.goal_footer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

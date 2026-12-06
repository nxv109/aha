package com.aha.wealth.presentation.goal

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.domain.goal.GoalStatus
import com.aha.wealth.presentation.goal.allocation.AllocateRoute
import com.aha.wealth.presentation.goal.allocation.AllocateViewModel
import com.aha.wealth.presentation.goal.allocation.EditAllocationRoute
import com.aha.wealth.presentation.goal.allocation.EditAllocationViewModel
import com.aha.wealth.presentation.goal.form.GoalFormRoute
import com.aha.wealth.presentation.goal.form.GoalFormViewModel

/**
 * G-S2 with its view models: the edit form (G-S3), the allocate sheet (G-S4) and the edit allocation sheet (G-S5)
 * open over it, and their snackbars show here.
 */
@Composable
fun GoalDetailRoute(
    onBack: () -> Unit,
    onDeleted: (String) -> Unit,
    createdName: String? = null,
    onCreatedShown: () -> Unit = {},
    viewModel: GoalDetailViewModel = hiltViewModel(),
    formViewModel: GoalFormViewModel = hiltViewModel(),
    allocateViewModel: AllocateViewModel = hiltViewModel(),
    editAllocationViewModel: EditAllocationViewModel = hiltViewModel(),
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
    LaunchedEffect(createdName) {
        if (createdName != null) {
            viewModel.show(GoalDetailMessage.Created(createdName))
            onCreatedShown()
        }
    }
    GoalDetailScreen(
        state = state,
        actions =
            GoalDetailActions(
                onBack = onBack,
                onEdit = {
                    (state as? GoalDetailUiState.Loaded)?.let { formViewModel.openEdit(it.detail.summary.goal.id) }
                },
                onPause = { viewModel.changeStatus(GoalStatus.PAUSED) },
                onComplete = { viewModel.changeStatus(GoalStatus.COMPLETED) },
                onResume = { viewModel.changeStatus(GoalStatus.ACTIVE) },
                onDelete = viewModel::requestDelete,
                onConfirmDelete = viewModel::confirmDelete,
                onDismissDelete = viewModel::dismissDelete,
                onAllocate = allocateViewModel::open,
                onOpenAllocation = editAllocationViewModel::open,
                onMessageShown = viewModel::onMessageShown,
            ),
        confirmingDelete = confirmingDelete,
        message = message,
    )
    GoalFormRoute(formViewModel) { viewModel.show(GoalDetailMessage.Saved) }
    AllocateRoute(allocateViewModel, viewModel::show)
    EditAllocationRoute(editAllocationViewModel, viewModel::show)
}

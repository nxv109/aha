package com.aha.wealth.presentation.goal.allocation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.presentation.goal.GoalDetailMessage

/** G-S4 over G-S2 while it is open; [onDone] gets its snackbar once. */
@Composable
fun AllocateRoute(
    viewModel: AllocateViewModel,
    onDone: (GoalDetailMessage) -> Unit,
) {
    val choices by viewModel.choices.collectAsStateWithLifecycle()
    val sheet by viewModel.sheet.collectAsStateWithLifecycle()
    val done by viewModel.done.collectAsStateWithLifecycle()
    LaunchedEffect(done) {
        done?.let {
            onDone(it)
            viewModel.onDoneHandled()
        }
    }
    val actions =
        remember(viewModel) {
            AllocateActions(viewModel::select, viewModel::onPercentChange, viewModel::save, viewModel::close)
        }
    val open = sheet ?: return
    AllocateSheet(choices ?: return, open, actions)
}

/** G-S5 over G-S2 while it is open; [onDone] gets "Đã gỡ phân bổ" once. */
@Composable
fun EditAllocationRoute(
    viewModel: EditAllocationViewModel,
    onDone: (GoalDetailMessage) -> Unit,
) {
    val choices by viewModel.choices.collectAsStateWithLifecycle()
    val sheet by viewModel.sheet.collectAsStateWithLifecycle()
    val done by viewModel.done.collectAsStateWithLifecycle()
    LaunchedEffect(done) {
        done?.let {
            onDone(it)
            viewModel.onDoneHandled()
        }
    }
    val actions =
        remember(viewModel) {
            EditAllocationActions(viewModel::onPercentChange, viewModel::save, viewModel::remove, viewModel::close)
        }
    val open = sheet ?: return
    val choice = choices?.of(open.assetId) ?: return
    EditAllocationSheet(choice, open, actions)
}

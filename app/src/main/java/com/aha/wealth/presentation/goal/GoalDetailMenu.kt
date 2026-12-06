package com.aha.wealth.presentation.goal

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.aha.wealth.R
import com.aha.wealth.domain.goal.GoalStatus

@Composable
internal fun GoalDetailMenu(
    status: GoalStatus,
    actions: GoalDetailActions,
) {
    var expanded by remember { mutableStateOf(false) }

    @Composable
    fun Item(
        label: Int,
        color: Color = Color.Unspecified,
        onClick: () -> Unit,
    ) = DropdownMenuItem(
        text = { Text(stringResource(label), color = color) },
        onClick = {
            expanded = false
            onClick()
        },
    )

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.goal_more))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Item(R.string.goal_edit, onClick = actions.onEdit)
            if (status == GoalStatus.ACTIVE) {
                Item(R.string.goal_pause, onClick = actions.onPause)
                Item(R.string.goal_complete, onClick = actions.onComplete)
            } else {
                Item(R.string.goal_resume_menu, onClick = actions.onResume)
            }
            Item(R.string.goal_delete, MaterialTheme.colorScheme.error, actions.onDelete)
        }
    }
}

@Composable
internal fun DeleteGoalDialog(
    name: String,
    actions: GoalDetailActions,
) {
    AlertDialog(
        onDismissRequest = actions.onDismissDelete,
        title = { Text(stringResource(R.string.goal_delete_title, name)) },
        text = { Text(stringResource(R.string.goal_delete_body)) },
        confirmButton = {
            TextButton(onClick = actions.onConfirmDelete) {
                Text(stringResource(R.string.goal_delete_confirm), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(
                onClick = actions.onDismissDelete,
            ) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

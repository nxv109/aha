package com.aha.wealth.presentation.platform.detail

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.aha.wealth.R
import com.aha.wealth.domain.platform.PlatformDetail
import com.aha.wealth.domain.platform.PlatformStatus

@Composable
internal fun PlatformDetailMenu(
    detail: PlatformDetail,
    actions: PlatformDetailActions,
) {
    var expanded by remember { mutableStateOf(false) }
    val platform = detail.item.platform

    @Composable
    fun Item(
        label: Int,
        onClick: () -> Unit,
    ) = DropdownMenuItem(
        text = { Text(stringResource(label)) },
        onClick = {
            expanded = false
            onClick()
        },
    )

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.more_options))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Item(R.string.platform_edit) { actions.onEdit(platform.id) }
            when (platform.status) {
                PlatformStatus.ACTIVE -> Item(R.string.platform_archive, actions.onArchive)
                PlatformStatus.ARCHIVED -> Item(R.string.platform_restore, actions.onRestore)
            }
            if (detail.canDelete) Item(R.string.platform_delete, actions.onDelete)
        }
    }
}

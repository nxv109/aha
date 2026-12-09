package com.aha.wealth.presentation.settings.csvexport

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import kotlinx.coroutines.launch

/** E-S1 of F-020, hosted by S-S1: the warning, the folder picker, the progress and the snackbar that ends it. */
@Composable
fun ExportCsvFlow(
    viewModel: ExportCsvViewModel,
    snackbar: SnackbarHostState,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) {
            viewModel.onFolderPicked(it?.toString())
        }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                ExportCsvEvent.OpenFolder -> {
                    picker.launch(null)
                }

                is ExportCsvEvent.Exported -> {
                    launch { snackbar.showSnackbar(resources.getString(R.string.export_csv_done, event.files)) }
                }

                ExportCsvEvent.Failed -> {
                    launch { snackbar.showSnackbar(resources.getString(R.string.export_csv_failed)) }
                }
            }
        }
    }
    ExportCsvDialogs(state, onCancel = viewModel::cancel, onChooseFolder = viewModel::chooseFolder)
}

@Composable
fun ExportCsvDialogs(
    state: ExportCsvUiState,
    onCancel: () -> Unit,
    onChooseFolder: () -> Unit,
) {
    state.confirmFiles?.let { files ->
        AlertDialog(
            onDismissRequest = onCancel,
            title = { Text(stringResource(R.string.export_csv_title)) },
            text = {
                Text(
                    stringResource(if (files > 2) R.string.export_csv_body_three else R.string.export_csv_body_two),
                )
            },
            confirmButton = {
                TextButton(onClick = onChooseFolder) { Text(stringResource(R.string.export_csv_choose_folder)) }
            },
            dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
    if (state.isExporting) {
        Dialog(
            onDismissRequest = {},
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        ) {
            Card(shape = RoundedCornerShape(AhaRadius.card)) {
                Row(
                    modifier = Modifier.padding(AhaSpace.xl),
                    horizontalArrangement = Arrangement.spacedBy(AhaSpace.lg),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(AhaSize.icon))
                    Text(stringResource(R.string.export_csv_progress), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

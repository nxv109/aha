package com.aha.wealth.presentation.settings.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.domain.backup.BackupDestination
import com.aha.wealth.domain.backup.PasswordProblem

private const val BACKUP_MIME_TYPE = "application/octet-stream"

/**
 * S-B2 of F-017 as a bottom sheet any screen can open (S-B1 now, the quick-update result later). It owns its
 * ViewModel and the file picker; [onSaved] gets the name of the file that was written and [onDismiss] closes it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportBackupSheet(
    onSaved: (fileName: String) -> Unit,
    onDismiss: () -> Unit,
    viewModel: ExportBackupViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BACKUP_MIME_TYPE)) { uri ->
            viewModel.onPicked(uri?.let { BackupDestination(it.toString()) })
        }
    val saved by rememberUpdatedState(onSaved)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ExportBackupEvent.OpenPicker -> picker.launch(event.fileName)
                is ExportBackupEvent.Saved -> saved(event.fileName)
            }
        }
    }
    val working by rememberUpdatedState(state.isWorking)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { !working })
    ModalBottomSheet(
        onDismissRequest = {
            if (!working) {
                viewModel.onDismiss()
                onDismiss()
            }
        },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = AhaRadius.bottomSheet, topEnd = AhaRadius.bottomSheet),
    ) {
        ExportBackupSheetContent(
            state = state,
            onPasswordChange = viewModel::onPasswordChange,
            onConfirmationChange = viewModel::onConfirmationChange,
            onToggleShow = viewModel::onToggleShowPasswords,
            onChoose = viewModel::onChooseLocation,
            modifier = Modifier.imePadding(),
        )
    }
}

@Composable
internal fun ExportBackupSheetContent(
    state: ExportBackupUiState,
    onPasswordChange: (String) -> Unit,
    onConfirmationChange: (String) -> Unit,
    onToggleShow: () -> Unit,
    onChoose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val idle = !state.isWorking
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = AhaSpace.screenPadding, end = AhaSpace.screenPadding, bottom = AhaSpace.lg),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.md),
    ) {
        Text(
            text = stringResource(R.string.backup_export_row),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        FileNameCard(state.fileName)
        PasswordField(
            value = state.password,
            onValueChange = onPasswordChange,
            label = stringResource(R.string.export_password_label),
            shown = state.showPasswords,
            enabled = idle,
            error =
                if (state.problem ==
                    PasswordProblem.TooShort
                ) {
                    stringResource(R.string.export_error_short)
                } else {
                    null
                },
            onToggleShow = onToggleShow,
        )
        PasswordField(
            value = state.confirmation,
            onValueChange = onConfirmationChange,
            label = stringResource(R.string.export_confirm_label),
            shown = state.showPasswords,
            enabled = idle,
            error =
                if (state.problem ==
                    PasswordProblem.Mismatch
                ) {
                    stringResource(R.string.export_error_mismatch)
                } else {
                    null
                },
        )
        Text(
            text = stringResource(R.string.export_password_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.writeFailed) {
            Text(
                text = stringResource(R.string.export_error_write),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        if (state.isWorking) {
            WorkingIndicator()
        } else {
            Button(onClick = onChoose, modifier = Modifier.fillMaxWidth().height(AhaSize.buttonHeight)) {
                Text(stringResource(R.string.export_choose))
            }
        }
    }
}

@Composable
private fun FileNameCard(name: String) {
    Card(
        shape = RoundedCornerShape(AhaRadius.md),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = AhaSpace.lg, vertical = AhaSpace.md),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.xxs),
        ) {
            Text(
                text = stringResource(R.string.export_file_name_label),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(name, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun WorkingIndicator() {
    Row(
        modifier = Modifier.fillMaxWidth().height(AhaSize.buttonHeight),
        horizontalArrangement = Arrangement.spacedBy(AhaSpace.md, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(modifier = Modifier.size(AhaSize.icon), strokeWidth = AhaSize.chartStroke)
        Text(stringResource(R.string.export_working), style = MaterialTheme.typography.labelLarge)
    }
}

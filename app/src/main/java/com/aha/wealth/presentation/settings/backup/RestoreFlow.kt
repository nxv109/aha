package com.aha.wealth.presentation.settings.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import java.time.ZoneId

class RestoreActions(
    val onPasswordChange: (String) -> Unit,
    val onContinue: () -> Unit,
    val onOverwrite: () -> Unit,
    val onDecline: () -> Unit,
    val onCloseError: () -> Unit,
    val onPickAnother: () -> Unit,
    val onDismissSheet: () -> Unit,
)

/**
 * S-B3 of F-017, hosted by S-B1: opens the system file picker when [trigger] changes, then walks the steps of the
 * restore as dialogs and a sheet. The restart that ends it is done by the use case.
 */
@Composable
fun RestoreFlow(
    trigger: Int,
    viewModel: RestoreViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            viewModel.onPicked(uri?.let { BackupDestination(it.toString()) })
        }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { picker.launch(arrayOf("*/*")) }
    }
    LaunchedEffect(trigger) { if (trigger > 0) viewModel.start() }
    RestoreFlowContent(
        state = state,
        actions =
            RestoreActions(
                onPasswordChange = viewModel::onPasswordChange,
                onContinue = viewModel::onContinue,
                onOverwrite = viewModel::onOverwrite,
                onDecline = viewModel::onDeclineOverwrite,
                onCloseError = viewModel::onCloseError,
                onPickAnother = viewModel::onPickAnother,
                onDismissSheet = viewModel::onDismiss,
            ),
    )
}

@Composable
internal fun RestoreFlowContent(
    state: RestoreUiState,
    actions: RestoreActions,
    zone: ZoneId = ZoneId.systemDefault(),
) {
    when (val step = state.step) {
        RestoreStep.Idle -> {
            Unit
        }

        is RestoreStep.Failed -> {
            RestoreErrorDialog(step.error, actions.onPickAnother, actions.onCloseError)
        }

        RestoreStep.SaveFailed -> {
            RestoreSaveFailedDialog(actions.onCloseError)
        }

        is RestoreStep.AskPassword -> {
            RestorePasswordSheet(step, state, actions, zone)
        }

        is RestoreStep.AskConfirm -> {
            RestoreConfirmDialog(step, state.isBusy, actions.onOverwrite, actions.onDecline)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RestorePasswordSheet(
    step: RestoreStep.AskPassword,
    state: RestoreUiState,
    actions: RestoreActions,
    zone: ZoneId,
) {
    var shown by rememberSaveable { mutableStateOf(false) }
    val busy by rememberUpdatedState(state.isBusy)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { !busy })
    ModalBottomSheet(
        onDismissRequest = { if (!busy) actions.onDismissSheet() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = AhaRadius.bottomSheet, topEnd = AhaRadius.bottomSheet),
    ) {
        Column(
            modifier =
                Modifier
                    .imePadding()
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = AhaSpace.screenPadding, end = AhaSpace.screenPadding, bottom = AhaSpace.lg),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.md),
        ) {
            Text(
                text = step.fileName,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.restore_created, BackupFormat.dateTime(step.header.createdAt, zone)),
                style = MaterialTheme.typography.bodyMedium,
            )
            step.upgradesTo?.let {
                Text(
                    text = stringResource(R.string.restore_old_schema, step.header.schemaVersion, it),
                    style = MaterialTheme.typography.bodySmall,
                    color = com.aha.wealth.core.designsystem.AhaTheme.extendedColors.warning,
                )
            }
            PasswordField(
                value = state.password,
                onValueChange = actions.onPasswordChange,
                label = stringResource(R.string.restore_password_label),
                shown = shown,
                enabled = !state.isBusy,
                error = if (step.wrongPassword) stringResource(R.string.restore_wrong_password) else null,
                onToggleShow = { shown = !shown },
            )
            if (state.isBusy) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(AhaSize.buttonHeight),
                    horizontalArrangement = Arrangement.spacedBy(AhaSpace.md, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(AhaSize.icon), strokeWidth = AhaSize.chartStroke)
                    Text(stringResource(R.string.restore_checking), style = MaterialTheme.typography.labelLarge)
                }
            } else {
                Button(
                    onClick = actions.onContinue,
                    enabled = state.password.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().height(AhaSize.buttonHeight),
                ) {
                    Text(stringResource(R.string.restore_continue))
                }
            }
        }
    }
}

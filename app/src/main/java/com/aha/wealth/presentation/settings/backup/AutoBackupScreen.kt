package com.aha.wealth.presentation.settings.backup

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTopAppBar
import com.aha.wealth.domain.backup.AutoBackupError

/** The folder picker with the permission the automatic backup needs kept across restarts. */
private class OpenBackupFolder : ActivityResultContracts.OpenDocumentTree() {
    override fun createIntent(
        context: Context,
        input: android.net.Uri?,
    ): Intent =
        super.createIntent(context, input).addFlags(
            Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
                Intent.FLAG_GRANT_PREFIX_URI_PERMISSION,
        )
}

class AutoBackupActions(
    val onToggle: (Boolean) -> Unit = {},
    val onChooseFolder: () -> Unit = {},
    val onChoosePeriod: () -> Unit = {},
    val onChangePassword: () -> Unit = {},
    val onBackUpNow: () -> Unit = {},
    val onPasswordChange: (String) -> Unit = {},
    val onConfirmationChange: (String) -> Unit = {},
    val onToggleShowPasswords: () -> Unit = {},
    val onSavePassword: () -> Unit = {},
    val onDismissPassword: () -> Unit = {},
    val onPeriod: (com.aha.wealth.domain.backup.AutoBackupPeriod) -> Unit = {},
    val onDismissPeriod: () -> Unit = {},
    val onConfirmDisable: () -> Unit = {},
    val onDismissDisable: () -> Unit = {},
)

@Composable
fun AutoBackupRoute(
    onBack: () -> Unit,
    viewModel: AutoBackupViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val running = stringResource(R.string.auto_running)
    val picker =
        rememberLauncherForActivityResult(OpenBackupFolder()) { uri -> viewModel.onFolderPicked(uri?.toString()) }
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose {}
    }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                AutoBackupEvent.OpenFolderPicker -> picker.launch(null)
                AutoBackupEvent.BackupStarted -> snackbar.showSnackbar(running)
            }
        }
    }
    AutoBackupScreen(
        state = state,
        actions =
            AutoBackupActions(
                onToggle = viewModel::onToggle,
                onChooseFolder = viewModel::onChooseFolder,
                onChoosePeriod = viewModel::onChoosePeriod,
                onChangePassword = viewModel::onChangePassword,
                onBackUpNow = viewModel::onBackUpNow,
                onPasswordChange = viewModel::onPasswordChange,
                onConfirmationChange = viewModel::onConfirmationChange,
                onToggleShowPasswords = viewModel::onToggleShowPasswords,
                onSavePassword = viewModel::onSavePassword,
                onDismissPassword = viewModel::onDismissPassword,
                onPeriod = viewModel::onPeriod,
                onDismissPeriod = viewModel::onDismissPeriod,
                onConfirmDisable = viewModel::onConfirmDisable,
                onDismissDisable = viewModel::onDismissDisable,
            ),
        onBack = onBack,
        snackbar = snackbar,
    )
}

/** S-B4 of F-017 (F-023): the switch, and once on, the folder, period, password, last run and "Sao lưu ngay". */
@Composable
fun AutoBackupScreen(
    state: AutoBackupUiState,
    actions: AutoBackupActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0),
        topBar = { AhaTopAppBar(title = stringResource(R.string.auto_title), onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = AhaSpace.screenPadding,
                        top = AhaSpace.sm,
                        end = AhaSpace.screenPadding,
                        bottom = AhaSpace.xl,
                    ),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.cardGap),
        ) {
            SwitchCard(state.enabled, actions.onToggle)
            if (state.folderRefused) {
                Text(
                    text = stringResource(R.string.auto_error_no_folder),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            if (state.enabled) {
                Rows(state, actions)
            }
        }
    }
    state.password?.let {
        AutoBackupPasswordSheet(
            state = it,
            onPasswordChange = actions.onPasswordChange,
            onConfirmationChange = actions.onConfirmationChange,
            onToggleShow = actions.onToggleShowPasswords,
            onSave = actions.onSavePassword,
            onDismiss = actions.onDismissPassword,
        )
    }
    if (state.askPeriod) AutoBackupPeriodDialog(state.period, actions.onPeriod, actions.onDismissPeriod)
    if (state.askDisable) AutoBackupDisableDialog(actions.onConfirmDisable, actions.onDismissDisable)
}

@Composable
private fun SwitchCard(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    Card(
        shape = RoundedCornerShape(AhaRadius.card),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        ListItem(
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            headlineContent = { Text(stringResource(R.string.auto_switch)) },
            supportingContent = { Text(stringResource(R.string.auto_switch_hint)) },
            trailingContent = { Switch(checked = enabled, onCheckedChange = onToggle) },
            modifier = Modifier.clickable { onToggle(!enabled) },
        )
    }
}

@Composable
private fun Rows(
    state: AutoBackupUiState,
    actions: AutoBackupActions,
) {
    ActionRow(
        title = stringResource(R.string.auto_folder_row),
        supporting = state.folderName.orEmpty(),
        onClick = actions.onChooseFolder,
    )
    ActionRow(
        title = stringResource(R.string.auto_period_row),
        supporting = periodLabel(state.period),
        onClick = actions.onChoosePeriod,
    )
    ActionRow(
        title = stringResource(R.string.auto_password_row),
        supporting = null,
        onClick = actions.onChangePassword,
    )
    ActionRow(
        title = stringResource(R.string.auto_last_run_row),
        supporting = state.lastRun?.let(BackupFormat::dateTime) ?: stringResource(R.string.auto_never_ran),
        error = state.error?.let { stringResource(errorText(it)) },
        onClick = null,
    )
    Button(
        onClick = actions.onBackUpNow,
        modifier = Modifier.fillMaxWidth().height(AhaSize.buttonHeight),
    ) {
        Text(stringResource(R.string.backup_now))
    }
}

private fun errorText(error: AutoBackupError): Int =
    when (error) {
        AutoBackupError.NO_FOLDER_ACCESS -> R.string.auto_error_no_folder
        AutoBackupError.WRITE_FAILED -> R.string.auto_error_write
        AutoBackupError.KEY_INVALID -> R.string.auto_error_key
    }

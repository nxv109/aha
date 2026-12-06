package com.aha.wealth.presentation.platform.form

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTopAppBar
import com.aha.wealth.domain.platform.PlatformError
import com.aha.wealth.domain.platform.PlatformType
import com.aha.wealth.domain.platform.PlatformValidation

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlatformFormScreen(
    state: PlatformFormUiState,
    onNameChange: (String) -> Unit,
    onTypeChange: (PlatformType) -> Unit,
    onNoteChange: (String) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
    onConfirmDiscard: () -> Unit,
    onDismissDiscard: () -> Unit,
    onRestoreArchived: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AhaTopAppBar(
                title = stringResource(if (state.isEditing) R.string.platform_edit_title else R.string.platform_add),
                onBack = onBack,
            )
        },
    ) { padding ->
        if (state.isLoading) return@Scaffold
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AhaSpace.screenPadding),
        ) {
            CountedTextField(
                value = state.name,
                onValueChange = onNameChange,
                label = stringResource(R.string.platform_field_name),
                count = state.nameCount,
                maxCount = PlatformValidation.NAME_MAX_LENGTH,
                errorMessage = state.nameError?.message(),
                singleLine = true,
            )
            if (state.nameError is PlatformError.NameTakenByArchived) {
                OutlinedButton(onClick = onRestoreArchived) { Text(stringResource(R.string.platform_restore)) }
            }
            PlatformTypeField(type = state.type, onTypeChange = onTypeChange)
            Spacer(Modifier.height(AhaSpace.lg))
            CountedTextField(
                value = state.note,
                onValueChange = onNoteChange,
                label = stringResource(R.string.platform_field_note),
                count = state.noteCount,
                maxCount = PlatformValidation.NOTE_MAX_LENGTH,
                errorMessage = state.noteError?.message(),
                singleLine = false,
            )
            Spacer(Modifier.height(AhaSpace.lg))
            Button(
                onClick = onSave,
                enabled = !state.isSaving,
                modifier = Modifier.fillMaxWidth().height(AhaSize.buttonHeight),
            ) { Text(stringResource(R.string.platform_save)) }
            Spacer(Modifier.height(AhaSpace.lg))
        }
    }
    if (state.showDiscardDialog) {
        AlertDialog(
            onDismissRequest = onDismissDiscard,
            title = { Text(stringResource(R.string.discard_changes_title)) },
            confirmButton = {
                TextButton(
                    onClick = onConfirmDiscard,
                ) { Text(stringResource(R.string.discard_changes_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = onDismissDiscard) { Text(stringResource(R.string.discard_changes_keep_editing)) }
            },
        )
    }
}

@Composable
fun PlatformFormRoute(
    onSaved: (platformId: String) -> Unit,
    onRestored: (platformId: String) -> Unit,
    onExit: () -> Unit,
    viewModel: PlatformFormViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.savedPlatformId) { state.savedPlatformId?.let(onSaved) }
    LaunchedEffect(state.restoredPlatformId) { state.restoredPlatformId?.let(onRestored) }
    LaunchedEffect(state.exitRequested) { if (state.exitRequested) onExit() }
    PlatformFormScreen(
        state = state,
        onNameChange = viewModel::onNameChange,
        onTypeChange = viewModel::onTypeChange,
        onNoteChange = viewModel::onNoteChange,
        onSave = viewModel::save,
        onBack = viewModel::requestExit,
        onConfirmDiscard = viewModel::confirmDiscard,
        onDismissDiscard = viewModel::dismissDiscard,
        onRestoreArchived = viewModel::restoreArchived,
    )
}

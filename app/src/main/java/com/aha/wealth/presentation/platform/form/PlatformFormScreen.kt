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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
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
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.platform_add)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.navigate_back),
                        )
                    }
                },
                windowInsets = WindowInsets(0),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { padding ->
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
                error = state.nameError,
                singleLine = true,
            )
            PlatformTypeField(type = state.type, onTypeChange = onTypeChange)
            Spacer(Modifier.height(AhaSpace.lg))
            CountedTextField(
                value = state.note,
                onValueChange = onNoteChange,
                label = stringResource(R.string.platform_field_note),
                count = state.noteCount,
                maxCount = PlatformValidation.NOTE_MAX_LENGTH,
                error = state.noteError,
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
    onExit: () -> Unit,
    viewModel: PlatformFormViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.savedPlatformId) { state.savedPlatformId?.let(onSaved) }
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
    )
}

package com.aha.wealth.presentation.csvimport

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTopAppBar
import com.aha.wealth.domain.csvimport.TemplateRows
import kotlinx.coroutines.launch

@Composable
fun ImportCsvRoute(
    onBack: () -> Unit,
    onImported: (Int) -> Unit,
    viewModel: ImportCsvViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current
    val imported by rememberUpdatedState(onImported)
    val openFile =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
            viewModel.onFilePicked(it?.toString())
        }
    val saveTemplate =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) {
            viewModel.onTemplateTarget(it?.toString())
        }
    LaunchedEffect(viewModel) {
        fun show(
            @StringRes message: Int,
        ) {
            launch { snackbar.showSnackbar(resources.getString(message)) }
        }
        viewModel.events.collect { event ->
            when (event) {
                ImportCsvEvent.OpenFile -> openFile.launch(arrayOf("*/*"))
                ImportCsvEvent.SaveTemplate -> saveTemplate.launch(TemplateRows.FILE_NAME)
                ImportCsvEvent.TemplateSaved -> show(R.string.import_template_saved)
                ImportCsvEvent.TemplateFailed -> show(R.string.import_template_failed)
                ImportCsvEvent.ImportFailed -> show(R.string.import_failed)
                is ImportCsvEvent.Imported -> imported(event.count)
            }
        }
    }
    ImportCsvScreen(
        state = state,
        onBack = onBack,
        onSaveTemplate = viewModel::saveTemplate,
        onPickFile = viewModel::pickFile,
        onImport = viewModel::importAll,
        onDismissFileError = viewModel::dismissFileError,
        snackbar = snackbar,
    )
}

/** I-S1 and I-S2 of F-016. */
@Composable
fun ImportCsvScreen(
    state: ImportCsvUiState,
    onBack: () -> Unit,
    onSaveTemplate: () -> Unit,
    onPickFile: () -> Unit,
    onImport: () -> Unit,
    onDismissFileError: () -> Unit,
    modifier: Modifier = Modifier,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0),
        topBar = { AhaTopAppBar(title = stringResource(R.string.import_title), onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            (state.step as? ImportStep.Preview)?.let {
                ImportPreviewAction(it.preview, state.isBusy, onPickFile, onImport)
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (state.isBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            when (val step = state.step) {
                ImportStep.Guide -> ImportGuide(state.isBusy, onSaveTemplate, onPickFile)
                is ImportStep.Preview -> ImportPreviewContent(step)
            }
        }
    }
    state.fileError?.let { error ->
        AlertDialog(
            onDismissRequest = onDismissFileError,
            title = { Text(stringResource(R.string.import_file_error_title)) },
            text = { Text(fileErrorText(error)) },
            confirmButton = { TextButton(onClick = onPickFile) { Text(stringResource(R.string.import_pick_another)) } },
            dismissButton = {
                TextButton(
                    onClick = onDismissFileError,
                ) { Text(stringResource(R.string.navigate_close)) }
            },
        )
    }
}

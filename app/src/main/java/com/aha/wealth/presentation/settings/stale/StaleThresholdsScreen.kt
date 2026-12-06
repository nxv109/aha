package com.aha.wealth.presentation.settings.stale

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTopAppBar
import com.aha.wealth.domain.stale.StaleThreshold
import com.aha.wealth.presentation.asset.label
import com.aha.wealth.presentation.platform.list.GroupedRow

data class StaleThresholdsActions(
    val onBack: () -> Unit = {},
    val onOpen: (categoryId: String) -> Unit = {},
    val onSave: (categoryId: String, days: Int) -> Unit = { _, _ -> },
    val onRequestReset: () -> Unit = {},
    val onConfirmReset: () -> Unit = {},
    val onDismissDialog: () -> Unit = {},
    val onMessageShown: () -> Unit = {},
)

@Composable
fun StaleThresholdsRoute(
    onBack: () -> Unit,
    viewModel: StaleThresholdsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val dialog by viewModel.dialog.collectAsStateWithLifecycle()
    val resetDone by viewModel.resetDone.collectAsStateWithLifecycle()
    StaleThresholdsScreen(
        state = state,
        dialog = dialog,
        resetDone = resetDone,
        actions =
            StaleThresholdsActions(
                onBack = onBack,
                onOpen = viewModel::open,
                onSave = viewModel::save,
                onRequestReset = viewModel::requestReset,
                onConfirmReset = viewModel::confirmReset,
                onDismissDialog = viewModel::dismissDialog,
                onMessageShown = viewModel::onMessageShown,
            ),
    )
}

/** S-T1 of F-008: the intro, one card with a row per active group, then "Đặt lại mặc định". */
@Composable
fun StaleThresholdsScreen(
    state: StaleThresholdsUiState,
    dialog: StaleThresholdsDialog?,
    resetDone: Boolean,
    actions: StaleThresholdsActions,
    modifier: Modifier = Modifier,
) {
    val snackbar = remember { SnackbarHostState() }
    val doneText = stringResource(R.string.stale_thresholds_reset_done)
    LaunchedEffect(resetDone) {
        if (resetDone) {
            snackbar.showSnackbar(doneText)
            actions.onMessageShown()
        }
    }
    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0),
        topBar = { AhaTopAppBar(title = stringResource(R.string.stale_thresholds_title), onBack = actions.onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (!state.isLoading) ThresholdList(state.thresholds, actions)
        }
    }
    when (dialog) {
        is StaleThresholdsDialog.Pick -> {
            ThresholdPickerDialog(
                dialog.threshold,
                actions.onSave,
                actions.onDismissDialog,
            )
        }

        StaleThresholdsDialog.ConfirmReset -> {
            ResetThresholdsDialog(actions.onConfirmReset, actions.onDismissDialog)
        }

        null -> {
            Unit
        }
    }
}

@Composable
private fun ThresholdList(
    thresholds: List<StaleThreshold>,
    actions: StaleThresholdsActions,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = AhaSpace.screenPadding, end = AhaSpace.screenPadding, bottom = AhaSpace.lg),
    ) {
        Text(
            text = stringResource(R.string.stale_thresholds_intro),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = AhaSpace.md),
        )
        thresholds.forEachIndexed { index, threshold ->
            GroupedRow(index, thresholds.size) {
                ThresholdRow(threshold, onClick = { actions.onOpen(threshold.category.id) })
            }
        }
        TextButton(
            onClick = actions.onRequestReset,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = AhaSpace.md),
        ) {
            Text(stringResource(R.string.stale_thresholds_reset))
        }
    }
}

@Composable
private fun ThresholdRow(
    threshold: StaleThreshold,
    onClick: () -> Unit,
) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        headlineContent = { Text(threshold.category.label()) },
        trailingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm),
            ) {
                Text(
                    text = stringResource(R.string.stale_threshold_days, threshold.days),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    )
}

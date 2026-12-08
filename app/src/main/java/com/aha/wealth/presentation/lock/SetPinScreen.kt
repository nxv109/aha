package com.aha.wealth.presentation.lock

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize

/** L1: shown on every launch until a PIN exists; [onFinished] runs once the PIN is stored. */
@Composable
fun SetPinRoute(
    onFinished: () -> Unit,
    viewModel: SetPinViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.isDone) { if (state.isDone) onFinished() }
    SetPinScreen(
        state = state,
        onDigit = viewModel::onDigit,
        onDelete = viewModel::onDelete,
        onReset = viewModel::onReset,
    )
}

@Composable
fun SetPinScreen(
    state: SetPinUiState,
    onDigit: (Int) -> Unit,
    onDelete: () -> Unit,
    onReset: () -> Unit,
) {
    val confirming = state.step == SetPinStep.CONFIRM
    PinScreenLayout(
        title = stringResource(if (confirming) R.string.lock_confirm_title else R.string.lock_set_title),
        subtitle = stringResource(if (confirming) R.string.lock_confirm_subtitle else R.string.lock_set_subtitle),
        entered = state.entered,
        error = if (state.mismatch) stringResource(R.string.lock_mismatch) else null,
        errorCount = state.errorCount,
        onDigit = onDigit,
        onDelete = onDelete,
        actions = {
            // Kept in place on the first step so the pad does not move between the two steps.
            Box(Modifier.heightIn(min = AhaSize.touchTarget), contentAlignment = Alignment.Center) {
                if (confirming) {
                    TextButton(
                        onClick = onReset,
                    ) { Text(stringResource(R.string.lock_reset)) }
                }
            }
        },
    )
}

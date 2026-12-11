package com.aha.wealth.presentation.lock

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaTopAppBar

/** L12: opened from the "Khoá ứng dụng" switch in Settings; [onFinished] runs once the lock is off. */
@Composable
fun TurnOffLockRoute(
    onBack: () -> Unit,
    onFinished: () -> Unit,
    viewModel: TurnOffLockViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.isDone) { if (state.isDone) onFinished() }
    TurnOffLockScreen(state = state, onBack = onBack, onDigit = viewModel::onDigit, onDelete = viewModel::onDelete)
}

@Composable
fun TurnOffLockScreen(
    state: TurnOffLockUiState,
    onBack: () -> Unit,
    onDigit: (Int) -> Unit,
    onDelete: () -> Unit,
) {
    val locked = state.lockedSeconds > 0
    val error =
        when {
            locked -> {
                stringResource(R.string.lock_locked_out, countdownText(state.lockedSeconds))
            }

            state.message is UnlockMessage.AttemptsLeft -> {
                stringResource(R.string.lock_wrong_pin_left, state.message.left)
            }

            state.message == UnlockMessage.Wrong -> {
                stringResource(R.string.lock_wrong_pin)
            }

            else -> {
                null
            }
        }
    PinScreenLayout(
        title = stringResource(R.string.lock_current_title),
        subtitle = null,
        entered = state.entered,
        error = error,
        errorCount = state.errorCount,
        onDigit = onDigit,
        onDelete = onDelete,
        padEnabled = !locked,
        systemBarInsets = false,
        topBar = { AhaTopAppBar(title = stringResource(R.string.lock_turn_off_title), onBack = onBack) },
    )
}

package com.aha.wealth.presentation.lock

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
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
import com.aha.wealth.core.designsystem.AhaTopAppBar

/** L3: opened from Settings; [onFinished] runs once the new PIN is stored. */
@Composable
fun ChangePinRoute(
    onBack: () -> Unit,
    onFinished: () -> Unit,
    viewModel: ChangePinViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.isDone) { if (state.isDone) onFinished() }
    ChangePinScreen(state = state, onBack = onBack, onDigit = viewModel::onDigit, onDelete = viewModel::onDelete)
}

@Composable
fun ChangePinScreen(
    state: ChangePinUiState,
    onBack: () -> Unit,
    onDigit: (Int) -> Unit,
    onDelete: () -> Unit,
) {
    val locked = state.lockedSeconds > 0
    val title =
        when (state.step) {
            ChangePinStep.CURRENT -> R.string.lock_current_title
            ChangePinStep.NEW -> R.string.lock_new_title
            ChangePinStep.CONFIRM -> R.string.lock_confirm_new_title
        }
    val subtitle =
        when (state.step) {
            ChangePinStep.CURRENT -> null
            ChangePinStep.NEW -> R.string.lock_set_subtitle
            ChangePinStep.CONFIRM -> R.string.lock_confirm_subtitle
        }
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

            state.mismatch && state.step == ChangePinStep.NEW -> {
                stringResource(R.string.lock_mismatch)
            }

            else -> {
                null
            }
        }
    PinScreenLayout(
        title = stringResource(title),
        subtitle = subtitle?.let { stringResource(it) },
        entered = state.entered,
        error = error,
        errorCount = state.errorCount,
        onDigit = onDigit,
        onDelete = onDelete,
        padEnabled = !locked,
        systemBarInsets = false,
        topBar = { AhaTopAppBar(title = stringResource(R.string.lock_change_title), onBack = onBack) },
    )
}

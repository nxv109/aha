package com.aha.wealth.presentation.lock

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSpace

/** L2: shown whenever the app is locked; [onUnlocked] runs once the right PIN has been typed. */
@Composable
fun UnlockRoute(
    onUnlocked: () -> Unit,
    viewModel: UnlockViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.isUnlocked) { if (state.isUnlocked) onUnlocked() }
    UnlockScreen(state = state, onDigit = viewModel::onDigit, onDelete = viewModel::onDelete)
}

@Composable
fun UnlockScreen(
    state: UnlockUiState,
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
        title = stringResource(R.string.lock_unlock_title),
        subtitle = null,
        entered = state.entered,
        error = error,
        errorCount = state.errorCount,
        onDigit = onDigit,
        onDelete = onDelete,
        padEnabled = !locked,
        footer = {
            Text(
                text = stringResource(R.string.lock_forgot_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = AhaSpace.sm),
            )
        },
    )
}

/** m:ss, as in "Thử lại sau 0:30". */
internal fun countdownText(seconds: Int) = "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"

package com.aha.wealth.presentation.settings

import android.Manifest
import android.annotation.SuppressLint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aha.wealth.R

/**
 * R7 of F-019: the app's explanation, then Android's permission dialog. It is only shown where Android 13+ has the
 * permission to ask for (`NotificationPrompt.daysToAsk`). [onAnswered] runs whatever Android's dialog returns.
 */
@SuppressLint("InlinedApi")
@Composable
fun NotificationPermissionPrompt(
    days: Int,
    onLater: () -> Unit,
    onAsk: () -> Unit,
    onAnswered: () -> Unit,
) {
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onAnswered() }
    AlertDialog(
        onDismissRequest = onLater,
        title = { Text(stringResource(R.string.notification_prompt_title)) },
        text = { Text(stringResource(R.string.notification_prompt_body, days)) },
        confirmButton = {
            TextButton(onClick = {
                onAsk()
                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }) { Text(stringResource(R.string.notification_prompt_allow)) }
        },
        dismissButton = {
            TextButton(onClick = onLater) { Text(stringResource(R.string.notification_prompt_later)) }
        },
    )
}

package com.aha.wealth.presentation.lock

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.domain.lock.AppLockManager
import com.aha.wealth.domain.lock.AppLockState

/**
 * Decides what the owner sees first. Only [AppLockState.Unlocked] draws [content]; the other two states draw their own
 * screen instead of it, never on top, so nothing of the app is in the tree behind a lock (L7). Back on a lock screen
 * sends the app to the background and never past the lock.
 */
@Composable
fun AppLockGate(
    manager: AppLockManager,
    content: @Composable () -> Unit,
) {
    val state by manager.state.collectAsStateWithLifecycle()
    val activity = LocalContext.current.findActivity()
    if (state != AppLockState.Unlocked) BackHandler { activity?.moveTaskToBack(true) }
    when (state) {
        AppLockState.NeedsSetup -> SetPinRoute(onFinished = manager::onPinSet)

        // The unlock screen arrives with the next task; until then a locked app shows an empty page.
        AppLockState.Locked -> Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {}

        AppLockState.Unlocked -> content()
    }
}

private tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

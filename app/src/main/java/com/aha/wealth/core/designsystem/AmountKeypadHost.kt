package com.aha.wealth.core.designsystem

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager

/**
 * Puts the amount keypad (F-027) under [content] while one of its money fields is focused, where the system
 * keyboard would be. Back, or a tap on a blank area, closes the keypad by clearing focus; the field commits
 * its expression when it loses focus (K6, K8).
 */
@Composable
fun AmountKeypadHost(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val state = remember { AmountKeypadState() }
    val focusManager = LocalFocusManager.current
    val active = state.active
    // Composed only while open, so it is the newest Back callback and runs before the screen's own.
    if (active != null) BackHandler { focusManager.clearFocus() }
    Column(modifier) {
        Box(Modifier.weight(1f, fill = false).pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } }) {
            CompositionLocalProvider(LocalAmountKeypad provides state, content = content)
        }
        if (active != null) {
            AmountKeypad(
                action = active.action,
                onKey = active::onKey,
                onEquals = active::onEquals,
                onAction = active::onAction,
            )
        }
    }
}

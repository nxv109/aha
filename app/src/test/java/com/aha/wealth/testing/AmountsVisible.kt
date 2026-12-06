package com.aha.wealth.testing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.core.designsystem.AmountVisibility
import com.aha.wealth.core.designsystem.LocalAmountVisibility

/**
 * [AhaTheme] with amounts shown, for screen tests that check numbers. Without it a screen shows every amount
 * hidden, as the app does before the setting is read (F-009 H2).
 */
@Composable
fun AmountsVisible(content: @Composable () -> Unit) {
    AhaTheme {
        CompositionLocalProvider(LocalAmountVisibility provides AmountVisibility.VISIBLE, content = content)
    }
}

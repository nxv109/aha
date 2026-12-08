package com.aha.wealth.presentation.lock

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize

private const val ROWS = 4
private const val DISABLED_ALPHA = 0.38f

/** A key is at most 1.5 touch targets tall; on a short screen it shrinks, but never below one touch target. */
private val MaxKeyHeight = AhaSize.touchTarget * 3 / 2

/**
 * The 3 × 4 number pad of the lock screens: 1–9, then [bottomStart] (the fingerprint key, or empty), 0, delete.
 * It shrinks with the height it is given and stops growing on a tall screen. A disabled pad is dimmed and ignores touch.
 */
@Composable
fun PinPad(
    onDigit: (Int) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    bottomStart: (@Composable () -> Unit)? = null,
) {
    BoxWithConstraints(modifier) {
        val keyHeight = (maxHeight / ROWS).coerceIn(AhaSize.touchTarget, MaxKeyHeight)
        Column(Modifier.fillMaxWidth().align(Alignment.Center)) {
            (0..2).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    (1..3).forEach { column ->
                        val digit = row * 3 + column
                        DigitKey(digit, keyHeight, enabled) { onDigit(digit) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth()) {
                Box(
                    Modifier.weight(1f).height(keyHeight),
                    contentAlignment = Alignment.Center,
                ) { bottomStart?.invoke() }
                DigitKey(0, keyHeight, enabled) { onDigit(0) }
                PadKey(keyHeight, enabled, onDelete) {
                    Icon(
                        painter = painterResource(R.drawable.ic_backspace),
                        contentDescription = stringResource(R.string.lock_pin_delete_description),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun RowScope.DigitKey(
    digit: Int,
    height: Dp,
    enabled: Boolean,
    onClick: () -> Unit,
) = PadKey(height, enabled, onClick) {
    Text(text = "$digit", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
}

@Composable
private fun RowScope.PadKey(
    height: Dp,
    enabled: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .weight(1f)
                .height(height)
                .alpha(if (enabled) 1f else DISABLED_ALPHA)
                .clip(MaterialTheme.shapes.large)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

package com.aha.wealth.core.designsystem

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.aha.wealth.R
import com.aha.wealth.domain.amount.AmountKey
import com.aha.wealth.domain.amount.AmountOperator

/** What the wide key at the bottom right does: close the keypad ("Xong") or move to the next field ("Tiếp"). */
enum class KeypadAction { DONE, NEXT }

/**
 * The amount keypad of F-027, shown in place of the system keyboard on money fields:
 * ```
 *  7    8    9    ÷
 *  4    5    6    ×
 *  1    2    3    −
 *  000  0    ⌫    +
 *  =         Xong / Tiếp
 * ```
 * A long press on ⌫ clears the field.
 */
@Composable
fun AmountKeypad(
    action: KeypadAction,
    onKey: (AmountKey) -> Unit,
    onEquals: () -> Unit,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(
            modifier = Modifier.navigationBarsPadding().padding(AhaSpace.xs),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.xs),
        ) {
            DigitRow(7, AmountOperator.DIVIDE, R.string.amount_keypad_divide, onKey)
            DigitRow(4, AmountOperator.TIMES, R.string.amount_keypad_times, onKey)
            DigitRow(1, AmountOperator.MINUS, R.string.amount_keypad_minus, onKey)
            KeyRow {
                TextKey("000", stringResource(R.string.amount_keypad_triple_zero)) { onKey(AmountKey.TripleZero) }
                TextKey("0") { onKey(AmountKey.Digit(0)) }
                Key(
                    description = stringResource(R.string.amount_keypad_delete),
                    onClick = { onKey(AmountKey.Delete) },
                    onLongClick = { onKey(AmountKey.Clear) },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_backspace),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                OperatorKey(AmountOperator.PLUS, R.string.amount_keypad_plus, onKey)
            }
            KeyRow {
                TextKey("=", stringResource(R.string.amount_keypad_equals), weight = 2f, onClick = onEquals)
                val label =
                    if (action ==
                        KeypadAction.NEXT
                    ) {
                        R.string.amount_keypad_next
                    } else {
                        R.string.amount_keypad_done
                    }
                Key(
                    weight = 2f,
                    background = MaterialTheme.colorScheme.primary,
                    onClick = onAction,
                ) {
                    Text(
                        text = stringResource(label),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun DigitRow(
    first: Int,
    operator: AmountOperator,
    description: Int,
    onKey: (AmountKey) -> Unit,
) = KeyRow {
    (first..first + 2).forEach { digit -> TextKey("$digit") { onKey(AmountKey.Digit(digit)) } }
    OperatorKey(operator, description, onKey)
}

@Composable
private fun KeyRow(content: @Composable RowScope.() -> Unit) =
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AhaSpace.xs),
        content = content,
    )

@Composable
private fun RowScope.OperatorKey(
    operator: AmountOperator,
    description: Int,
    onKey: (AmountKey) -> Unit,
) = TextKey(
    text = operator.symbol.toString(),
    description = stringResource(description),
    color = MaterialTheme.colorScheme.primary,
) { onKey(AmountKey.Operator(operator)) }

@Composable
private fun RowScope.TextKey(
    text: String,
    description: String? = null,
    weight: Float = 1f,
    color: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) = Key(description = description, weight = weight, onClick = onClick) {
    Text(text = text, style = MaterialTheme.typography.headlineSmall, color = color)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RowScope.Key(
    onClick: () -> Unit,
    description: String? = null,
    weight: Float = 1f,
    background: Color = MaterialTheme.colorScheme.surface,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .weight(weight)
                .height(AhaSize.touchTarget)
                .focusProperties { canFocus = false }
                .clip(MaterialTheme.shapes.medium)
                .background(background)
                .combinedClickable(role = Role.Button, onLongClick = onLongClick, onClick = onClick)
                .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

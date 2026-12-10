package com.aha.wealth.presentation.asset.form

import androidx.annotation.StringRes
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.insertTextAtCursor
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setText
import androidx.compose.ui.text.input.ImeAction
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AmountFieldHandle
import com.aha.wealth.core.designsystem.AmountKeypadState
import com.aha.wealth.core.designsystem.KeypadAction
import com.aha.wealth.core.designsystem.rememberEnteredMoneyFormatter
import com.aha.wealth.domain.amount.AmountExpression
import com.aha.wealth.domain.amount.AmountKey
import com.aha.wealth.domain.amount.AmountResult

/**
 * A money field typed on the amount keypad (F-027). The field keeps the expression; the view model only sees its
 * result, sent on every key press, so numbers worked out from the field follow the typing (plan AD1, AD2).
 */
@Composable
internal fun AmountTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    error: String?,
    keypad: AmountKeypadState,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    imeAction: ImeAction = ImeAction.Default,
    onImeAction: (() -> Unit)? = null,
    /** A line under the field while it shows neither an error nor a preview. */
    hint: String? = null,
) {
    val field = rememberAmountField(value, onValueChange, imeAction, onImeAction)
    DisposableEffect(keypad, field) {
        keypad.register(field)
        onDispose { keypad.unregister(field) }
    }
    LaunchedEffect(value) { field.follow(value) }
    val bringIntoView = remember { BringIntoViewRequester() }
    val open = keypad.active === field
    LaunchedEffect(open) {
        if (open) {
            withFrameNanos {}
            bringIntoView.bringIntoView()
        }
    }
    val shownError = field.ownError?.let { stringResource(it) } ?: error
    val preview = field.preview()?.let { stringResource(R.string.amount_preview, rememberEnteredMoneyFormatter()(it)) }
    OutlinedTextField(
        value = field.expression,
        onValueChange = {},
        readOnly = true,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        suffix = { Text(stringResource(R.string.asset_form_currency_symbol)) },
        isError = shownError != null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = imeAction),
        keyboardActions = KeyboardActions(onAny = { field.onAction() }),
        visualTransformation = AmountExpressionTransformation,
        shape = RoundedCornerShape(AhaRadius.input),
        supportingText = { Text(shownError ?: preview ?: hint.orEmpty()) },
        modifier =
            modifier
                .bringIntoViewRequester(bringIntoView)
                .onFocusChanged { field.onFocus(it.isFocused, keypad) }
                .semantics {
                    if (shownError != null) error(shownError)
                    setText { field.replace(AmountExpression.sanitize(it.text)) }
                    insertTextAtCursor { field.replace(AmountExpression.sanitize(field.expression + it.text)) }
                },
    )
}

@Composable
private fun rememberAmountField(
    value: String,
    onValueChange: (String) -> Unit,
    imeAction: ImeAction,
    onImeAction: (() -> Unit)?,
): AmountField {
    val expression = rememberSaveable { mutableStateOf(AmountExpression.sanitize(value)) }
    val send = rememberUpdatedState(onValueChange)
    val next = rememberUpdatedState(onImeAction)
    val focusManager = LocalFocusManager.current
    val action = rememberUpdatedState(if (imeAction == ImeAction.Next) KeypadAction.NEXT else KeypadAction.DONE)
    return remember { AmountField(expression, action, { send.value(it) }, { next.value }, focusManager) }
}

private class AmountField(
    private val text: MutableState<String>,
    private val actionState: State<KeypadAction>,
    private val send: (String) -> Unit,
    private val next: () -> (() -> Unit)?,
    private val focusManager: FocusManager,
) : AmountFieldHandle {
    override val action: KeypadAction get() = actionState.value

    val expression: String get() = text.value

    @get:StringRes
    var ownError: Int? by mutableStateOf(null)
        private set

    private var focused = false

    override fun onKey(key: AmountKey) {
        replace(AmountExpression.type(text.value, key))
    }

    override fun onEquals() {
        commit()
    }

    override fun onAction() {
        if (!commit()) return
        next()?.invoke() ?: focusManager.clearFocus()
    }

    /** K6, K7: a whole result replaces the expression; a negative one stays, so the view model's check shows it. */
    override fun commit(): Boolean =
        when (val result = AmountExpression.evaluate(text.value)) {
            AmountResult.Empty -> {
                text.value = ""
                true
            }

            is AmountResult.Value -> {
                if (result.amount.signum() >= 0) text.value = result.amount.toPlainString()
                true
            }

            AmountResult.DivideByZero -> {
                fail(R.string.amount_error_divide_by_zero)
            }

            AmountResult.TooLarge -> {
                fail(R.string.amount_error_too_large)
            }
        }

    fun replace(expression: String): Boolean {
        text.value = expression
        ownError = null
        when (val result = AmountExpression.evaluate(expression)) {
            AmountResult.Empty -> send("")
            is AmountResult.Value -> send(result.amount.toPlainString())
            else -> Unit
        }
        return true
    }

    /** AD2: the view model changed the value (prefill, reset), so the expression gives way. */
    fun follow(value: String) {
        val result = AmountExpression.evaluate(text.value)
        val current =
            when (result) {
                AmountResult.Empty -> ""
                is AmountResult.Value -> result.amount.toPlainString()
                else -> return
            }
        if (current != value) {
            text.value = AmountExpression.sanitize(value)
            ownError = null
        }
    }

    fun preview(): java.math.BigDecimal? =
        (AmountExpression.evaluate(text.value) as? AmountResult.Value)
            ?.takeIf { AmountExpression.hasOperator(text.value) }
            ?.amount

    fun onFocus(
        isFocused: Boolean,
        keypad: AmountKeypadState,
    ) {
        if (isFocused == focused) return
        focused = isFocused
        if (isFocused) {
            keypad.open(this)
        } else {
            commit()
            keypad.close(this)
        }
    }

    private fun fail(
        @StringRes message: Int,
    ): Boolean {
        ownError = message
        return false
    }
}

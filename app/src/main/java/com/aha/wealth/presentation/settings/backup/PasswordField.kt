package com.aha.wealth.presentation.settings.backup

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius

/**
 * A password box: masked, with a show / hide button, the password keyboard, and no suggestions or auto-correct.
 * [error] is shown under it; the show / hide button is for the first box only ([onToggleShow] null hides it).
 */
@Composable
internal fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    shown: Boolean,
    enabled: Boolean,
    error: String? = null,
    onToggleShow: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        enabled = enabled,
        singleLine = true,
        isError = error != null,
        supportingText = error?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
        visualTransformation = if (shown) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
        trailingIcon =
            onToggleShow?.let {
                {
                    IconButton(onClick = it, enabled = enabled) {
                        Icon(
                            painter =
                                painterResource(
                                    if (shown) R.drawable.ic_visibility_off else R.drawable.ic_visibility,
                                ),
                            contentDescription =
                                stringResource(
                                    if (shown) R.string.password_hide else R.string.password_show,
                                ),
                        )
                    }
                }
            },
        shape = RoundedCornerShape(AhaRadius.input),
        modifier = modifier.fillMaxWidth(),
    )
}

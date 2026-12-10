package com.aha.wealth.presentation.asset.form

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.LocalAmountKeypad
import com.aha.wealth.domain.platform.Platform
import com.aha.wealth.domain.platform.PlatformValidation
import com.aha.wealth.presentation.asset.AssetFormat
import java.time.LocalDate

@Composable
internal fun AssetTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    error: String?,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    maxCount: Int? = null,
    numeric: NumericInput? = null,
    suffix: String? = null,
    singleLine: Boolean = true,
    imeAction: ImeAction = ImeAction.Default,
    onImeAction: (() -> Unit)? = null,
) {
    val keypad = LocalAmountKeypad.current
    if (numeric == NumericInput.AMOUNT && keypad != null) {
        AmountTextField(value, onValueChange, label, error, keypad, modifier, placeholder, imeAction, onImeAction)
        return
    }
    val suffixText =
        suffix ?: if (numeric == NumericInput.AMOUNT) stringResource(R.string.asset_form_currency_symbol) else null
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        suffix = suffixText?.let { { Text(it) } },
        isError = error != null,
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 3,
        keyboardOptions =
            KeyboardOptions(keyboardType = numeric?.keyboardType ?: KeyboardType.Text, imeAction = imeAction),
        keyboardActions =
            onImeAction?.let { action -> KeyboardActions(onAny = { action() }) } ?: KeyboardActions.Default,
        visualTransformation = if (numeric != null) AmountVisualTransformation else VisualTransformation.None,
        shape = RoundedCornerShape(AhaRadius.input),
        supportingText = { SupportingLine(error, maxCount?.let { PlatformValidation.charCount(value) to it }) },
        modifier = modifier.fillMaxWidth().semantics { if (error != null) error(error) },
    )
}

internal enum class NumericInput(
    val keyboardType: KeyboardType,
) {
    AMOUNT(KeyboardType.Number),
    QUANTITY(KeyboardType.Decimal),
}

@Composable
private fun SupportingLine(
    error: String?,
    count: Pair<Int, Int>?,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm)) {
        Text(text = error.orEmpty(), modifier = Modifier.weight(1f))
        count?.let { (used, max) ->
            Text(
                text = stringResource(R.string.platform_char_count, used, max),
                color = if (used > max) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlatformChips(
    platforms: List<Platform>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onAddPlatform: () -> Unit,
    error: String?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.xs)) {
        FieldLabel(stringResource(R.string.asset_form_platform))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm)) {
            platforms.forEach { platform ->
                FilterChip(
                    selected = platform.id == selectedId,
                    onClick = { onSelect(platform.id) },
                    label = { Text(platform.name) },
                )
            }
            AssistChip(
                onClick = onAddPlatform,
                label = { Text(stringResource(R.string.asset_form_new_platform)) },
                leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
            )
        }
        if (error != null) {
            Text(text = error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
internal fun DateField(
    date: LocalDate,
    error: String?,
    onClick: () -> Unit,
    label: String = stringResource(R.string.asset_form_date),
    hint: String? = stringResource(R.string.asset_form_source),
) {
    val interactions = remember { MutableInteractionSource() }
    LaunchedEffect(interactions) {
        interactions.interactions.collect { if (it is PressInteraction.Release) onClick() }
    }
    OutlinedTextField(
        value = AssetFormat.date(date),
        onValueChange = {},
        readOnly = true,
        label = { Text(label) },
        trailingIcon = { Icon(Icons.Filled.DateRange, contentDescription = null) },
        isError = error != null,
        singleLine = true,
        shape = RoundedCornerShape(AhaRadius.input),
        interactionSource = interactions,
        supportingText = (error ?: hint)?.let { { Text(it) } },
        modifier = Modifier.fillMaxWidth().padding(top = AhaSpace.xs).semantics { if (error != null) error(error) },
    )
}

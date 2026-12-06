package com.aha.wealth.presentation.goal.form

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.domain.goal.GoalError
import com.aha.wealth.presentation.goal.monthFormatter
import java.time.YearMonth

/** "Quỹ khẩn cấp", "Nghỉ hưu", "Tích luỹ dài hạn", "Mua xe": a tap fills the name. Only when creating. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GoalSuggestions(
    name: String,
    onPick: (String) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm)) {
        stringArrayResource(R.array.goal_suggestions).forEach { suggestion ->
            FilterChip(
                selected = name == suggestion,
                onClick = { onPick(suggestion) },
                label = { Text(suggestion) },
            )
        }
    }
}

/** "Hạn (tuỳ chọn)": shows MM/yyyy or nothing; a tap opens the month picker. */
@Composable
internal fun GoalMonthField(
    month: YearMonth?,
    error: String?,
    onClick: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    LaunchedEffect(interactions) {
        interactions.interactions.collect { if (it is PressInteraction.Release) onClick() }
    }
    OutlinedTextField(
        value = month?.format(monthFormatter).orEmpty(),
        onValueChange = {},
        readOnly = true,
        label = { Text(stringResource(R.string.goal_form_month)) },
        trailingIcon = { Icon(Icons.Filled.DateRange, contentDescription = null) },
        isError = error != null,
        singleLine = true,
        shape = RoundedCornerShape(AhaRadius.input),
        interactionSource = interactions,
        supportingText = { Text(error.orEmpty()) },
        modifier = Modifier.fillMaxWidth().semantics { if (error != null) error(error) },
    )
}

/** The sentence of the first of [candidates] in these errors, or null. */
@Composable
internal fun Set<GoalError>.messageFor(vararg candidates: GoalError): String? =
    candidates.firstOrNull { it in this }?.let { stringResource(it.messageRes) }

private val GoalError.messageRes: Int
    get() =
        when (this) {
            GoalError.NameEmpty -> R.string.goal_error_name_empty
            GoalError.NameTooLong -> R.string.goal_error_name_too_long
            GoalError.NameTaken -> R.string.goal_error_name_taken
            GoalError.TargetInvalid -> R.string.goal_error_target
            GoalError.MonthInPast -> R.string.goal_error_month_past
            GoalError.DescriptionTooLong -> R.string.goal_error_description_too_long
        }

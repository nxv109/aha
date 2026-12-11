package com.aha.wealth.presentation.goal.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AmountKeypadHost
import com.aha.wealth.core.designsystem.commitAmountsThen
import com.aha.wealth.domain.goal.GoalError
import com.aha.wealth.domain.goal.GoalInput
import com.aha.wealth.domain.goal.GoalValidation
import com.aha.wealth.domain.goal.allocation.PaceHint
import com.aha.wealth.presentation.asset.form.AssetTextField
import com.aha.wealth.presentation.asset.form.DiscardDialog
import com.aha.wealth.presentation.asset.form.NumericInput
import com.aha.wealth.presentation.goal.PaceText
import java.time.LocalDate
import java.time.YearMonth

class GoalFormActions(
    val onNameChange: (String) -> Unit = {},
    val onTargetChange: (String) -> Unit = {},
    val onMonthChange: (YearMonth?) -> Unit = {},
    val onDescriptionChange: (String) -> Unit = {},
    val onSave: () -> Unit = {},
    val onRequestClose: () -> Unit = {},
    val onConfirmDiscard: () -> Unit = {},
    val onDismissDiscard: () -> Unit = {},
)

/** G-S3 in a bottom sheet. Swiping it away or tapping outside with typed changes asks "Bỏ thay đổi?" first. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalFormSheet(
    state: GoalFormState,
    actions: GoalFormActions,
) {
    val dirty by rememberUpdatedState(state.isDirty)
    val sheetState =
        rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = { target ->
                val keep = target == SheetValue.Hidden && dirty
                if (keep) actions.onRequestClose()
                !keep
            },
        )
    ModalBottomSheet(
        onDismissRequest = actions.onRequestClose,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = AhaRadius.bottomSheet, topEnd = AhaRadius.bottomSheet),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        GoalFormContent(state, actions, Modifier.imePadding())
    }
}

@Composable
fun GoalFormContent(
    state: GoalFormState,
    actions: GoalFormActions,
    modifier: Modifier = Modifier,
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val draft = state.draft
    val errors = state.errors
    AmountKeypadHost(modifier) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = AhaSpace.screenPadding, end = AhaSpace.screenPadding, bottom = AhaSpace.lg),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.sm),
        ) {
            Text(
                text = stringResource(if (state.isEdit) R.string.goal_edit else R.string.goal_create),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            if (!state.isEdit) GoalSuggestions(draft.name, actions.onNameChange)
            AssetTextField(
                value = draft.name,
                onValueChange = actions.onNameChange,
                label = stringResource(R.string.goal_form_name),
                placeholder = stringResource(R.string.goal_form_name_hint),
                error = errors.messageFor(GoalError.NameEmpty, GoalError.NameTooLong, GoalError.NameTaken),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm)) {
                // H6: what is being typed stays readable while amounts are hidden.
                AssetTextField(
                    value = draft.targetAmount,
                    onValueChange = actions.onTargetChange,
                    label = stringResource(R.string.goal_form_target),
                    error = errors.messageFor(GoalError.TargetInvalid),
                    modifier = Modifier.weight(1f),
                    numeric = NumericInput.AMOUNT,
                )
                GoalMonthField(
                    draft.targetMonth,
                    errors.messageFor(GoalError.MonthInPast),
                    onClick = { picking = true },
                    modifier = Modifier.weight(1f),
                )
            }
            if (!state.isEdit) NewGoalPace(draft, state.today)
            AssetTextField(
                value = draft.description,
                onValueChange = actions.onDescriptionChange,
                label = stringResource(R.string.goal_form_description),
                error = errors.messageFor(GoalError.DescriptionTooLong),
                singleLine = false,
            )
            Button(
                onClick = commitAmountsThen(actions.onSave),
                modifier = Modifier.fillMaxWidth().padding(top = AhaSpace.sm),
            ) {
                Text(stringResource(if (state.isEdit) R.string.goal_form_save else R.string.goal_create))
            }
        }
    }
    if (picking) {
        MonthYearPickerDialog(
            month = draft.targetMonth,
            current = YearMonth.from(state.today),
            onPick = {
                actions.onMonthChange(it)
                picking = false
            },
            onClear = {
                actions.onMonthChange(null)
                picking = false
            },
            onDismiss = { picking = false },
        )
    }
    if (state.showDiscard) DiscardDialog(actions.onConfirmDiscard, actions.onDismissDiscard)
}

/** What a new goal asks of each month, once its target and deadline are typed; the deadline checks stay with the save. */
@Composable
private fun NewGoalPace(
    draft: GoalInput,
    today: LocalDate,
) {
    val target = GoalValidation.targetAmount(draft.targetAmount) ?: return
    val month = draft.targetMonth ?: return
    val pace = PaceHint.ofMissing(target, month, today) as? PaceHint.PerMonth ?: return
    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(AhaRadius.md)) {
        PaceText(
            pace,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(AhaSpace.md),
        )
    }
}

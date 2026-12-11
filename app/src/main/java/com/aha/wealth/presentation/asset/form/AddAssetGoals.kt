package com.aha.wealth.presentation.asset.form

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaStepScaffold
import com.aha.wealth.core.designsystem.StepProgress
import com.aha.wealth.core.designsystem.rememberMoneyFormatter
import com.aha.wealth.domain.goal.allocation.AllocationRules
import com.aha.wealth.presentation.goal.allocation.PercentField
import java.math.BigDecimal

class GoalStepActions(
    val onBack: () -> Unit,
    val onToggle: (goalId: String) -> Unit,
    val onPercentChange: (goalId: String, text: String) -> Unit,
    val onSkip: () -> Unit,
    val onContinue: () -> Unit,
)

/** G-S7 "Phân bổ vào mục tiêu", step 3/4 of the add flow (F-011 rev 4): a percent of the new asset per goal. */
@Composable
internal fun AddAssetGoals(
    state: AssetFormUiState,
    actions: GoalStepActions,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = actions.onBack)
    val goals = state.goals
    val value = state.addedValue ?: BigDecimal.ZERO
    AhaStepScaffold(
        title = stringResource(R.string.asset_goals_title),
        onNavigate = actions.onBack,
        modifier = modifier,
        progress = StepProgress(stringResource(R.string.asset_add_step, 3), step = 3, count = 4),
        bottomBar = {
            Row(horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm)) {
                OutlinedButton(
                    onClick = actions.onSkip,
                    modifier = Modifier.weight(1f).heightIn(min = AhaSize.buttonHeight),
                ) { Text(stringResource(R.string.asset_goals_skip)) }
                Button(
                    onClick = actions.onContinue,
                    enabled = !goals.over,
                    modifier = Modifier.weight(1f).heightIn(min = AhaSize.buttonHeight),
                ) { Text(stringResource(R.string.asset_add_continue)) }
            }
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(start = AhaSpace.screenPadding, end = AhaSpace.screenPadding, bottom = AhaSpace.xl),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.lg),
        ) {
            Text(
                text = stringResource(R.string.asset_goals_lead),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(AhaRadius.card))
                    .padding(horizontal = AhaSpace.cardPadding),
            ) {
                goals.choices.forEachIndexed { index, goal ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    GoalRow(goal, goals, value, actions)
                }
            }
            GoalTotals(goals, value)
        }
    }
}

@Composable
private fun GoalRow(
    goal: GoalChoice,
    goals: GoalStep,
    value: BigDecimal,
    actions: GoalStepActions,
) {
    val money = rememberMoneyFormatter()
    val picked = goal.id in goals.picked
    Column(Modifier.padding(vertical = AhaSpace.md), verticalArrangement = Arrangement.spacedBy(AhaSpace.sm)) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .toggleable(value = picked, role = Role.Checkbox, onValueChange = { actions.onToggle(goal.id) }),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AhaSpace.md),
        ) {
            Checkbox(checked = picked, onCheckedChange = null)
            Column {
                Text(goal.name, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = stringResource(R.string.asset_goals_holding, money(goal.held), money(goal.target)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (picked) {
            PercentField(
                value = goals.picked[goal.id].orEmpty(),
                onValueChange = { actions.onPercentChange(goal.id, it) },
                error = if (goal.id in goals.missing) stringResource(R.string.allocate_error_whole) else null,
                approx = null,
                note = goals.amountOf(goal.id, value)?.let { stringResource(R.string.allocate_approx, money(it)) },
            )
        }
    }
}

@Composable
private fun GoalTotals(
    goals: GoalStep,
    value: BigDecimal,
) {
    val money = rememberMoneyFormatter()
    val allocated = goals.percents.keys.sumOf { goals.amountOf(it, value) ?: BigDecimal.ZERO }
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(AhaRadius.card))
                .padding(AhaSpace.cardPadding),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.xs),
    ) {
        TotalRow(stringResource(R.string.asset_goals_value), money(value))
        TotalRow(
            stringResource(R.string.asset_goals_allocated),
            stringResource(R.string.asset_goals_allocated_value, goals.total, money(allocated)),
        )
        TotalRow(
            stringResource(R.string.asset_goals_free),
            stringResource(
                R.string.asset_goals_free_value,
                (AllocationRules.MAX_PERCENT - goals.total).coerceAtLeast(0),
            ),
        )
        if (goals.over) {
            Text(
                text = stringResource(R.string.asset_allocations_over),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun TotalRow(
    label: String,
    value: String,
) {
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelLarge)
    }
}

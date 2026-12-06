package com.aha.wealth.presentation.goal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.domain.goal.GoalStatus
import com.aha.wealth.domain.goal.GoalSummary
import com.aha.wealth.presentation.asset.AssetFormat

@Composable
fun GoalsRoute(
    onOpenGoal: (String) -> Unit,
    onCreateGoal: () -> Unit,
    viewModel: GoalsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    GoalsScreen(state, onOpenGoal, onCreateGoal)
}

/** G-S1: the goals tab. */
@Composable
fun GoalsScreen(
    state: GoalsUiState,
    onOpenGoal: (String) -> Unit,
    onCreateGoal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(horizontal = AhaSpace.screenPadding)) {
            Text(
                stringResource(R.string.tab_goals),
                style = MaterialTheme.typography.titleLarge,
                modifier =
                    Modifier
                        .heightIn(
                            min = AhaSize.touchTarget,
                        ).padding(top = AhaSpace.md)
                        .semantics { heading() },
            )
            val overview = (state as? GoalsUiState.Content)?.overview ?: return@Column
            if (overview.isEmpty) {
                GoalsEmpty(onCreateGoal)
                return@Column
            }
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = AhaSpace.sm),
                verticalArrangement = Arrangement.spacedBy(AhaSpace.cardGap),
            ) {
                if (overview.total.signum() > 0) GoalsSummaryCard(overview)
                overview.active.forEach { GoalCard(it) { onOpenGoal(it.goal.id) } }
                FoldedGoals(R.string.goals_paused_section, overview.paused, onOpenGoal)
                FoldedGoals(R.string.goals_completed_section, overview.completed, onOpenGoal)
                Spacer(Modifier.heightIn(min = AhaSize.fab + AhaSpace.xl))
            }
        }
        if ((state as? GoalsUiState.Content)?.overview?.isEmpty == false) {
            FloatingActionButton(
                onClick = onCreateGoal,
                modifier = Modifier.align(Alignment.BottomEnd).padding(AhaSpace.lg),
            ) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.goal_create))
            }
        }
    }
}

@Composable
private fun GoalsEmpty(onCreateGoal: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = AhaSpace.xl),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.lg, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.goals_empty_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.goals_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onCreateGoal) { Text(stringResource(R.string.goals_empty_action)) }
    }
}

/** "Tạm dừng · {n}" or "Đã hoàn thành · {n}": folded until its title is tapped; nothing when empty. */
@Composable
private fun FoldedGoals(
    titleRes: Int,
    goals: List<GoalSummary>,
    onOpenGoal: (String) -> Unit,
) {
    if (goals.isEmpty()) return
    var expanded by rememberSaveable(titleRes) { mutableStateOf(false) }
    Column {
        Surface(onClick = { expanded = !expanded }, color = MaterialTheme.colorScheme.background) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = AhaSize.touchTarget),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(titleRes, goals.size),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                )
            }
        }
        if (expanded) goals.forEach { FoldedGoalRow(it) { onOpenGoal(it.goal.id) } }
    }
}

@Composable
private fun FoldedGoalRow(
    summary: GoalSummary,
    onClick: () -> Unit,
) {
    val goal = summary.goal
    val date = goal.statusChangedAt?.let(AssetFormat::dateOf).orEmpty()
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Surface(onClick = onClick, color = MaterialTheme.colorScheme.background) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = AhaSize.touchTarget).padding(vertical = AhaSpace.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(goal.name, style = MaterialTheme.typography.bodyLarge)
                Text(
                    stringResource(
                        if (goal.status ==
                            GoalStatus.PAUSED
                        ) {
                            R.string.goals_paused_since
                        } else {
                            R.string.goals_completed_on
                        },
                        date,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                stringResource(R.string.goal_percent, summary.progress.percent),
                style = MaterialTheme.typography.titleSmall,
            )
        }
    }
}

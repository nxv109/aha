package com.aha.wealth.presentation.goal

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.domain.goal.GoalStatus
import com.aha.wealth.domain.goal.GoalSummary
import com.aha.wealth.presentation.asset.AssetFormat

internal const val FOLDED_GOALS_CARD_TAG = "folded-goals-card"

/** "Tạm dừng · {n}" or "Đã hoàn thành · {n}": folded until its title is tapped; nothing when empty. */
@Composable
internal fun FoldedGoals(
    titleRes: Int,
    goals: List<GoalSummary>,
    onOpenGoal: (String) -> Unit,
) {
    if (goals.isEmpty()) return
    var expanded by rememberSaveable(titleRes) { mutableStateOf(false) }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(AhaRadius.card),
        modifier = Modifier.fillMaxWidth().testTag(FOLDED_GOALS_CARD_TAG),
    ) {
        Column {
            Surface(onClick = { expanded = !expanded }, color = Color.Transparent) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(
                            min = AhaSize.touchTarget,
                        ).padding(horizontal = AhaSpace.cardPadding),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(titleRes, goals.size),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        stringResource(if (expanded) R.string.goals_section_hide else R.string.goals_section_show),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(AhaSpace.xs))
                    Icon(
                        painterResource(if (expanded) R.drawable.ic_chevron_up else R.drawable.ic_chevron_down),
                        contentDescription = null,
                    )
                }
            }
            if (expanded) goals.forEach { FoldedGoalRow(it) { onOpenGoal(it.goal.id) } }
        }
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
    Surface(onClick = onClick, color = Color.Transparent) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = AhaSize.touchTarget)
                .padding(horizontal = AhaSpace.cardPadding, vertical = AhaSpace.sm),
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

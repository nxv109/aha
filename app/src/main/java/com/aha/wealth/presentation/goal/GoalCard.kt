package com.aha.wealth.presentation.goal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.domain.goal.GoalSummary
import com.aha.wealth.domain.goal.GoalsOverview
import com.aha.wealth.presentation.asset.AssetFormat
import java.math.BigDecimal

internal const val GOALS_SUMMARY_BAR_TAG = "goals-summary-bar"

/** "Đã phân bổ cho mục tiêu": the part of the total held by goals and what is left. */
@Composable
internal fun GoalsSummaryCard(overview: GoalsOverview) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(AhaRadius.card),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(AhaSpace.cardPadding), verticalArrangement = Arrangement.spacedBy(AhaSpace.xs)) {
            Text(
                stringResource(R.string.goals_summary_label),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            overview.allocatedShare?.let {
                Text(
                    stringResource(R.string.goals_summary_share, AssetFormat.percent(it)),
                    style = MaterialTheme.typography.headlineSmall,
                )
                AllocatedShareBar(it)
            }
            MoneySentence(
                R.string.goals_summary_unallocated,
                overview.unallocated,
                overview.total,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** The share of the total held by goals as a bar, the way a goal's own progress is drawn. */
@Composable
private fun AllocatedShareBar(share: BigDecimal) {
    val description = stringResource(R.string.goals_summary_share, AssetFormat.percent(share))
    LinearProgressIndicator(
        progress = { (share.toFloat() / 100f).coerceIn(0f, 1f) },
        modifier =
            Modifier
                .fillMaxWidth()
                .height(AhaSize.progressBarHeight)
                .testTag(GOALS_SUMMARY_BAR_TAG)
                .semantics { contentDescription = description },
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {},
    )
}

/** One active goal on G-S1; the whole card opens G-S2. */
@Composable
internal fun GoalCard(
    summary: GoalSummary,
    onClick: () -> Unit,
) {
    val goal = summary.goal
    val progress = summary.progress
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(AhaRadius.card),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(AhaSpace.cardPadding), verticalArrangement = Arrangement.spacedBy(AhaSpace.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(goal.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        deadlineText(goal.targetMonth, summary.monthsLeft),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    stringResource(R.string.goal_percent, progress.percent),
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            GoalProgressBar(progress.percent)
            Row(horizontalArrangement = Arrangement.spacedBy(AhaSpace.md)) {
                MoneySentence(
                    R.string.goal_held_of_target,
                    progress.held,
                    goal.targetAmount,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                MissingText(progress.missing)
            }
            summary.pace?.let {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(AhaRadius.sm)) {
                    PaceText(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = AhaSpace.md, vertical = AhaSpace.sm),
                    )
                }
            }
        }
    }
}

/** "Còn thiếu {x}", or "Đã đủ số tiền" once the goal holds enough. */
@Composable
internal fun MissingText(missing: java.math.BigDecimal?) {
    if (missing == null) {
        Text(stringResource(R.string.goal_enough), style = MaterialTheme.typography.bodyMedium)
    } else {
        MoneySentence(R.string.goal_missing, missing, style = MaterialTheme.typography.bodyMedium)
    }
}

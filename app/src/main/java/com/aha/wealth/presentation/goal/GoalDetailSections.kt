package com.aha.wealth.presentation.goal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AmountLarge
import com.aha.wealth.core.designsystem.MoneyText
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.goal.GoalDetail
import com.aha.wealth.domain.goal.GoalStatus
import com.aha.wealth.domain.goal.allocation.AllocatedAsset

internal const val GOAL_HISTORY_CARD_TAG = "goal-history-card"
internal const val GOAL_ASSETS_CARD_TAG = "goal-assets-card"

/** "Đang tạm dừng." / "Đã hoàn thành." with its note and "Tiếp tục"; nothing for an active goal. */
@Composable
internal fun GoalStatusBanner(
    status: GoalStatus,
    onResume: () -> Unit,
) {
    val (title, note) =
        when (status) {
            GoalStatus.ACTIVE -> return
            GoalStatus.PAUSED -> R.string.goal_paused_title to R.string.goal_paused_note
            GoalStatus.COMPLETED -> R.string.goal_completed_title to R.string.goal_completed_note
        }
    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(AhaRadius.card)) {
        Row(
            Modifier.fillMaxWidth().padding(start = AhaSpace.lg, end = AhaSpace.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(stringResource(title)) }
                    append(" ")
                    append(stringResource(note))
                },
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f).padding(vertical = AhaSpace.md),
            )
            TextButton(onClick = onResume) { Text(stringResource(R.string.goal_resume)) }
        }
    }
}

/** Name, description, deadline, what the goal holds against its target, the bar, what is missing and the pace hint. */
@Composable
internal fun GoalProgressHeader(detail: GoalDetail) {
    val summary = detail.summary
    val goal = summary.goal
    Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.xs)) {
        Text(goal.name, style = MaterialTheme.typography.headlineSmall)
        goal.description?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            deadlineText(goal.targetMonth, summary.monthsLeft),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        MoneyText(summary.progress.held, style = AmountLarge, modifier = Modifier.padding(top = AhaSpace.sm))
        MoneySentence(
            R.string.goal_of_target,
            goal.targetAmount,
            summary.progress.percent,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        GoalProgressBar(summary.progress.percent, Modifier.padding(vertical = AhaSpace.xs))
        MissingText(summary.progress.missing)
        summary.pace?.let {
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(AhaRadius.md)) {
                PaceText(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(AhaSpace.md),
                )
            }
        }
    }
}

/** One section of the detail on its own surface, as the prototype draws "Lịch sử tiến độ" and "Tài sản đã phân bổ". */
@Composable
internal fun SectionCard(
    tag: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(AhaRadius.card),
        modifier = Modifier.fillMaxWidth().testTag(tag),
    ) {
        Column(
            Modifier.padding(AhaSpace.cardPadding),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.sm),
            content = content,
        )
    }
}

/** A section title with its subtitle on the right. */
@Composable
internal fun SectionTitle(
    title: String,
    subtitle: String,
) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** "Tài sản đã phân bổ": one row per asset, the empty line, and "Phân bổ thêm tài sản" for an active goal. */
@Composable
internal fun GoalAssetsSection(
    detail: GoalDetail,
    onOpenAllocation: (String) -> Unit,
    onAllocate: () -> Unit,
) {
    SectionCard(GOAL_ASSETS_CARD_TAG) {
        SectionTitle(
            stringResource(R.string.goal_assets_title),
            stringResource(R.string.goal_assets_count, detail.assets.size),
        )
        if (detail.assets.isEmpty()) {
            Text(
                stringResource(R.string.goal_assets_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        detail.assets.forEachIndexed { index, asset ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            GoalAssetRow(asset) { onOpenAllocation(asset.assetId) }
        }
        if (detail.summary.goal.status == GoalStatus.ACTIVE) {
            OutlinedButton(
                onClick = onAllocate,
                modifier = Modifier.fillMaxWidth().heightIn(min = AhaSize.buttonHeight),
            ) {
                Text(stringResource(R.string.goal_allocate_more))
            }
        }
    }
}

@Composable
private fun GoalAssetRow(
    asset: AllocatedAsset,
    onClick: () -> Unit,
) {
    Surface(onClick = onClick, color = Color.Transparent) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = AhaSize.touchTarget).padding(vertical = AhaSpace.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(asset.name, style = MaterialTheme.typography.bodyLarge)
                Text(
                    stringResource(
                        if (asset.status ==
                            AssetStatus.STOPPED
                        ) {
                            R.string.goal_asset_share_stopped
                        } else {
                            R.string.goal_asset_share
                        },
                        asset.percent,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            MoneyText(asset.amount, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

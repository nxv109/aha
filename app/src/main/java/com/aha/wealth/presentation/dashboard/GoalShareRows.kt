package com.aha.wealth.presentation.dashboard

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AmountVisibility
import com.aha.wealth.core.designsystem.LocalAmountVisibility
import com.aha.wealth.core.designsystem.ShareListItem
import com.aha.wealth.core.designsystem.rememberMoneyFormatter
import com.aha.wealth.domain.goal.GoalShare
import com.aha.wealth.domain.goal.GoalShares
import com.aha.wealth.presentation.asset.AssetFormat
import java.math.BigDecimal

/**
 * The "Mục tiêu" tab of S0: every goal holding something (M12) with "Đạt {x}% · mục tiêu {đích}", then "Chưa phân
 * bổ", which cannot be tapped. Without allocations, only that row and a hint. No bar: goals have no colours.
 */
@Composable
internal fun GoalShareRows(
    shares: GoalShares,
    onOpenGoal: (String) -> Unit,
) {
    Column {
        shares.goals.forEach { share ->
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            GoalShareRow(share) { onOpenGoal(share.goal.id) }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ShareListItem(
            headline = stringResource(R.string.dashboard_goal_unallocated),
            summary = stringResource(R.string.dashboard_goal_unallocated_summary),
            amount = shares.unallocated,
            share = shareText(shares.unallocatedShare),
            onClick = null,
            // No chevron: keep its room so the amounts line up with the goal rows.
            modifier = Modifier.heightIn(min = AhaSize.touchTarget).padding(end = AhaSize.icon + AhaSpace.sm),
        )
        if (shares.goals.isEmpty()) {
            Text(
                stringResource(R.string.dashboard_goal_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = AhaSpace.sm),
            )
        }
    }
}

@Composable
private fun GoalShareRow(
    share: GoalShare,
    onClick: () -> Unit,
) {
    val money = rememberMoneyFormatter()
    val hidden = LocalAmountVisibility.current == AmountVisibility.HIDDEN
    val percent = share.progress.percent
    ShareListItem(
        headline = share.goal.name,
        summary = stringResource(R.string.dashboard_goal_summary, percent, money(share.goal.targetAmount)),
        summaryDescription =
            if (hidden) {
                stringResource(R.string.dashboard_goal_summary, percent, stringResource(R.string.amount_hidden))
            } else {
                null
            },
        amount = share.progress.held,
        share = shareText(share.sharePercent),
        onClick = onClick,
        modifier = Modifier.heightIn(min = AhaSize.touchTarget),
        showChevron = true,
    )
}

@Composable
private fun shareText(percent: BigDecimal?): String? =
    percent?.let { stringResource(R.string.asset_share_percent, AssetFormat.percent(it)) }

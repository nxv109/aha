package com.aha.wealth.presentation.asset.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.MoneyText
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.goal.AssetAllocations
import com.aha.wealth.domain.goal.Goal
import com.aha.wealth.domain.goal.GoalStatus
import com.aha.wealth.domain.goal.allocation.AllocationRules
import java.math.BigDecimal

/**
 * S7's "Phân bổ vào mục tiêu": a row per goal holding part of the asset and the unallocated rest. A tracked asset
 * without goals is invited to allocate; a stopped one without goals has no card.
 */
@Composable
internal fun AssetAllocationCard(
    allocations: AssetAllocations,
    status: AssetStatus,
    onEdit: () -> Unit,
    onOpenGoal: (goalId: String) -> Unit,
) {
    val shares = allocations.shares
    if (shares.isEmpty() && status == AssetStatus.STOPPED) return
    SectionCard(
        title = stringResource(R.string.asset_allocation_title),
        action =
            if (shares.isEmpty()) {
                null
            } else {
                { TextButton(onClick = onEdit) { Text(stringResource(R.string.asset_allocation_edit)) } }
            },
    ) {
        if (shares.isEmpty()) {
            Text(
                stringResource(R.string.asset_allocation_none),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onEdit, modifier = Modifier.padding(vertical = AhaSpace.md)) {
                Text(stringResource(R.string.allocate_action))
            }
            return@SectionCard
        }
        AllocatedBar(AllocationRules.MAX_PERCENT - allocations.freePercent)
        shares.forEach { share ->
            ShareRow(goalLabel(share.goal), share.percent, share.amount) { onOpenGoal(share.goal.id) }
        }
        ShareRow(stringResource(R.string.asset_allocation_unallocated), allocations.freePercent, allocations.freeAmount)
    }
}

/** The goal's name, with "· Tạm dừng" or "· Đã xong" when it is not active. */
@Composable
internal fun goalLabel(goal: Goal): String =
    when (goal.status) {
        GoalStatus.ACTIVE -> goal.name
        GoalStatus.PAUSED -> stringResource(R.string.goal_label_paused, goal.name)
        GoalStatus.COMPLETED -> stringResource(R.string.goal_label_completed, goal.name)
    }

/** Allocated in `primary`, free in `surfaceVariant`; decoration only, the rows say the same. */
@Composable
private fun AllocatedBar(percent: Int) {
    Box(
        Modifier
            .padding(bottom = AhaSpace.sm)
            .fillMaxWidth()
            .height(AhaSize.progressBarHeight)
            .clip(RoundedCornerShape(AhaRadius.full))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clearAndSetSemantics {},
    ) {
        Box(
            Modifier
                .fillMaxWidth(percent / AllocationRules.MAX_PERCENT.toFloat())
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.primary),
        )
    }
}

@Composable
private fun ShareRow(
    label: String,
    percent: Int,
    amount: BigDecimal,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .heightIn(min = AhaSize.touchTarget),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AhaSpace.md),
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(
            stringResource(R.string.goal_percent, percent),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        MoneyText(amount, style = MaterialTheme.typography.bodyMedium)
    }
}

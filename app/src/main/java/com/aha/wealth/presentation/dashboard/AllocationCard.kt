package com.aha.wealth.presentation.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.MoneyText
import com.aha.wealth.domain.asset.AssetGroup
import com.aha.wealth.domain.dashboard.Dashboard
import com.aha.wealth.presentation.asset.AssetFormat
import com.aha.wealth.presentation.asset.categoryColor
import com.aha.wealth.presentation.asset.label
import com.aha.wealth.presentation.platform.list.PlatformRow

/** "Phân bổ tài sản": the Nhóm | Nền tảng switch, then the bar and group rows, or the platform rows. */
@Composable
internal fun AllocationCard(
    dashboard: Dashboard,
    tab: AllocationTab,
    onSelectTab: (AllocationTab) -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenPlatform: (String) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(AhaRadius.card),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(AhaSpace.cardPadding),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.lg),
        ) {
            Text(
                text = stringResource(R.string.dashboard_allocation),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            TabSwitch(tab, onSelectTab)
            when (tab) {
                AllocationTab.CATEGORY -> CategoryShares(dashboard, onOpenCategory)
                AllocationTab.PLATFORM -> PlatformShares(dashboard, onOpenPlatform)
            }
        }
    }
}

@Composable
private fun TabSwitch(
    tab: AllocationTab,
    onSelectTab: (AllocationTab) -> Unit,
) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        AllocationTab.entries.forEachIndexed { index, item ->
            SegmentedButton(
                selected = tab == item,
                onClick = { onSelectTab(item) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = AllocationTab.entries.size),
                label = { Text(stringResource(item.labelRes)) },
            )
        }
    }
}

private val AllocationTab.labelRes: Int
    get() =
        when (this) {
            AllocationTab.CATEGORY -> R.string.dashboard_tab_category
            AllocationTab.PLATFORM -> R.string.dashboard_tab_platform
        }

@Composable
private fun CategoryShares(
    dashboard: Dashboard,
    onOpenCategory: (String) -> Unit,
) {
    val total = dashboard.total
    if (total.signum() > 0) {
        AllocationBar(
            dashboard.byCategory.map {
                BarSegment(it.total.toFloat() / total.toFloat(), categoryColor(it.categoryId))
            },
        )
    }
    Column {
        dashboard.byCategory.forEach { group ->
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            CategoryRow(group, onClick = { onOpenCategory(group.categoryId) })
        }
    }
}

/** No bar here: colours belong to groups, not platforms. */
@Composable
private fun PlatformShares(
    dashboard: Dashboard,
    onOpenPlatform: (String) -> Unit,
) {
    Column {
        dashboard.byPlatform.forEach { item ->
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            PlatformRow(item, onClick = { onOpenPlatform(item.platform.id) }, showChevron = true)
        }
    }
}

@Composable
private fun CategoryRow(
    group: AssetGroup,
    onClick: () -> Unit,
) {
    ListItem(
        modifier =
            Modifier
                .heightIn(min = AhaSize.touchTarget)
                .clickable(onClick = onClick)
                .semantics(mergeDescendants = true) {},
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = {
            Box(Modifier.size(AhaSize.iconSm / 2).background(categoryColor(group.categoryId), CircleShape))
        },
        headlineContent = { Text(group.category.label()) },
        supportingContent = { Text(stringResource(R.string.platform_asset_count, group.items.size)) },
        trailingContent = { AmountAndShare(group) },
    )
}

@Composable
private fun AmountAndShare(group: AssetGroup) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm)) {
        Column(horizontalAlignment = Alignment.End) {
            MoneyText(amount = group.total, style = MaterialTheme.typography.bodyLarge)
            group.sharePercent?.let {
                Text(
                    text = stringResource(R.string.asset_share_percent, AssetFormat.percent(it)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

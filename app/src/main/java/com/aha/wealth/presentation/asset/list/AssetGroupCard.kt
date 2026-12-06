package com.aha.wealth.presentation.asset.list

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.MoneyText
import com.aha.wealth.domain.asset.AssetGroup
import com.aha.wealth.domain.asset.AssetListItem
import com.aha.wealth.presentation.asset.AssetFormat
import com.aha.wealth.presentation.asset.categoryColor
import com.aha.wealth.presentation.asset.label
import com.aha.wealth.presentation.asset.labelRes
import com.aha.wealth.presentation.stale.StaleBadge

private val transparentRow
    @Composable get() = ListItemDefaults.colors(containerColor = Color.Transparent)

@Composable
internal fun AssetGroupHeader(group: AssetGroup) {
    Row(
        modifier = Modifier.padding(top = AhaSpace.lg, bottom = AhaSpace.sm).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm),
    ) {
        Box(Modifier.size(AhaSize.iconSm / 2).background(categoryColor(group.categoryId), CircleShape))
        Text(
            text =
                stringResource(
                    R.string.asset_group_header,
                    group.category.label(),
                    group.items.size,
                ),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(1f),
        )
        Column(horizontalAlignment = Alignment.End) {
            MoneyText(amount = group.total, style = MaterialTheme.typography.titleSmall)
            group.sharePercent?.let {
                Text(
                    text = stringResource(R.string.asset_share_percent, AssetFormat.percent(it)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun AssetRow(
    item: AssetListItem,
    onClick: () -> Unit,
) {
    val quantity = item.current.quantity
    val unit = item.asset.unit
    val details =
        if (quantity != null && unit != null) {
            stringResource(
                R.string.asset_row_platform_quantity,
                item.platformName,
                AssetFormat.quantity(quantity),
                stringResource(unit.labelRes),
            )
        } else {
            item.platformName
        }
    val stoppedAt = item.asset.stoppedAt
    ListItem(
        modifier = Modifier.clickable(onClick = onClick).semantics(mergeDescendants = true) {},
        colors = transparentRow,
        headlineContent = { Text(item.asset.name) },
        supportingContent = {
            Column {
                Text(details)
                if (stoppedAt != null) Text(stringResource(R.string.asset_stopped_on, AssetFormat.dateOf(stoppedAt)))
                item.staleDays?.let { StaleBadge(it) }
            }
        },
        trailingContent = { MoneyText(amount = item.current.value, style = MaterialTheme.typography.bodyLarge) },
    )
}

@Composable
internal fun StoppedHeader(
    count: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    ListItem(
        modifier = Modifier.clickable(onClick = onToggle),
        colors = transparentRow,
        headlineContent = {
            Text(
                text = stringResource(R.string.asset_stopped_header, count),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        trailingContent = {
            Icon(
                imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
            )
        },
    )
}

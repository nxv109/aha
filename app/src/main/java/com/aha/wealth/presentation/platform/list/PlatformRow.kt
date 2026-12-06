package com.aha.wealth.presentation.platform.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.MoneyText
import com.aha.wealth.domain.platform.PlatformHoldings
import com.aha.wealth.domain.platform.PlatformListItem
import com.aha.wealth.presentation.asset.AssetFormat
import com.aha.wealth.presentation.asset.label
import com.aha.wealth.presentation.platform.icon
import com.aha.wealth.presentation.platform.labelRes

private val transparentRow
    @Composable get() = ListItemDefaults.colors(containerColor = Color.Transparent)

@Composable
internal fun PlatformRow(
    item: PlatformListItem,
    onClick: () -> Unit,
    showChevron: Boolean = false,
) {
    val platform = item.platform
    ListItem(
        modifier = Modifier.clickable(onClick = onClick).semantics(mergeDescendants = true) {},
        colors = transparentRow,
        leadingContent = {
            Icon(platform.type.icon, contentDescription = stringResource(platform.type.labelRes))
        },
        headlineContent = { Text(platform.name) },
        supportingContent = { Text(holdingsSummary(item.holdings)) },
        trailingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm),
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    MoneyText(amount = item.holdings.totalValue, style = MaterialTheme.typography.bodyLarge)
                    item.sharePercent?.let {
                        Text(
                            text = stringResource(R.string.asset_share_percent, AssetFormat.percent(it)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (showChevron) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
    )
}

/** "{N} tài sản · {nhóm}", naming at most two groups by value and eliding the rest. */
@Composable
private fun holdingsSummary(holdings: PlatformHoldings): String {
    if (holdings.categories.isEmpty()) return stringResource(R.string.platform_asset_count, holdings.assetCount)
    val names = holdings.categories.take(MAX_NAMED_GROUPS).map { it.label() }
    val groups = names.joinToString(", ") + if (holdings.categories.size > MAX_NAMED_GROUPS) "…" else ""
    return stringResource(R.string.platform_asset_summary, holdings.assetCount, groups)
}

private const val MAX_NAMED_GROUPS = 2

@Composable
internal fun ArchivedHeader(
    count: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    ListItem(
        modifier = Modifier.clickable(onClick = onToggle),
        colors = transparentRow,
        headlineContent = {
            Text(
                text = stringResource(R.string.platform_archived_header, count),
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

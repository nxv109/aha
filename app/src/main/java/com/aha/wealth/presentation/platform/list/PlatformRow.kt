package com.aha.wealth.presentation.platform.list

import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.ShareListItem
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
    ShareListItem(
        headline = platform.name,
        summary = holdingsSummary(item.holdings),
        amount = item.holdings.totalValue,
        share = item.sharePercent?.let { stringResource(R.string.asset_share_percent, AssetFormat.percent(it)) },
        onClick = onClick,
        leading = { Icon(platform.type.icon, contentDescription = stringResource(platform.type.labelRes)) },
        showChevron = showChevron,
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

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
import androidx.compose.ui.semantics.semantics
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.MoneyText
import com.aha.wealth.domain.platform.PlatformListItem
import com.aha.wealth.presentation.platform.icon
import com.aha.wealth.presentation.platform.labelRes

private val transparentRow
    @Composable get() = ListItemDefaults.colors(containerColor = Color.Transparent)

@Composable
internal fun PlatformRow(
    item: PlatformListItem,
    onClick: () -> Unit,
) {
    val platform = item.platform
    ListItem(
        modifier = Modifier.clickable(onClick = onClick).semantics(mergeDescendants = true) {},
        colors = transparentRow,
        leadingContent = {
            Icon(platform.type.icon, contentDescription = stringResource(platform.type.labelRes))
        },
        headlineContent = { Text(platform.name) },
        supportingContent = {
            Text(stringResource(R.string.platform_asset_count, item.holdings.assetCount))
        },
        trailingContent = {
            MoneyText(amount = item.holdings.totalValue, style = MaterialTheme.typography.bodyLarge)
        },
    )
}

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

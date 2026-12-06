package com.aha.wealth.core.designsystem

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import java.math.BigDecimal

/** From this system font scale on, a row's amount leaves the end of the row for the space under its summary. */
private const val LARGE_FONT_SCALE = 1.5f

/**
 * A row of a name, a summary, an amount and its share of the total, such as a platform or a group with its holdings.
 * Without [onClick] the row cannot be tapped.
 * At a large system font the amount and share move under the summary and only the chevron stays at the end, so the
 * name keeps the row's width instead of breaking letter by letter.
 */
@Composable
fun ShareListItem(
    headline: String,
    summary: String,
    amount: BigDecimal,
    share: String?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    showChevron: Boolean = false,
    summaryDescription: String? = null,
) {
    val stacked = LocalDensity.current.fontScale >= LARGE_FONT_SCALE
    ListItem(
        modifier =
            modifier
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .semantics(mergeDescendants = true) {},
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = leading,
        headlineContent = { Text(headline) },
        supportingContent = {
            if (stacked) {
                Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.xs)) {
                    Summary(summary, summaryDescription)
                    AmountAndShare(amount, share, Alignment.Start)
                }
            } else {
                Summary(summary, summaryDescription)
            }
        },
        trailingContent =
            if (stacked && !showChevron) {
                null
            } else {
                {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm),
                    ) {
                        if (!stacked) AmountAndShare(amount, share, Alignment.End)
                        if (showChevron) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            },
    )
}

/** [description] replaces what TalkBack reads, e.g. "Số tiền đã ẩn" for a masked amount inside the summary. */
@Composable
private fun Summary(
    text: String,
    description: String?,
) {
    Text(
        text,
        modifier =
            if (description !=
                null
            ) {
                Modifier.semantics { contentDescription = description }
            } else {
                Modifier
            },
    )
}

@Composable
private fun AmountAndShare(
    amount: BigDecimal,
    share: String?,
    alignment: Alignment.Horizontal,
) {
    Column(horizontalAlignment = alignment) {
        MoneyText(amount = amount, style = MaterialTheme.typography.bodyLarge)
        share?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

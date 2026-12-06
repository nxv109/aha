package com.aha.wealth.presentation.asset.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.domain.asset.AssetDetail
import com.aha.wealth.presentation.asset.AssetFormat
import com.aha.wealth.presentation.asset.label
import com.aha.wealth.presentation.asset.labelRes

@Composable
internal fun AssetInfo(
    detail: AssetDetail,
    onOpenPlatform: (platformId: String) -> Unit,
) {
    val asset = detail.asset
    val empty = stringResource(R.string.asset_detail_empty_value)
    SectionCard(title = stringResource(R.string.asset_detail_info)) {
        InfoRow(stringResource(R.string.asset_detail_category), detail.category.label())
        InfoRow(
            label = stringResource(R.string.asset_detail_platform),
            value = detail.platformName,
            onClick = { onOpenPlatform(asset.platformId) },
        )
        InfoRow(stringResource(R.string.asset_detail_method), stringResource(asset.valuationMethod.labelRes))
        asset.unit?.let { InfoRow(stringResource(R.string.asset_detail_unit), stringResource(it.labelRes)) }
        InfoRow(stringResource(R.string.asset_detail_currency), asset.currency)
        InfoRow(stringResource(R.string.asset_detail_created), AssetFormat.dateOf(asset.createdAt))
        InfoRow(stringResource(R.string.asset_detail_note), asset.note ?: empty)
    }
}

@Composable
private fun InfoRow(
    label: String,
    value: String,
    onClick: (() -> Unit)? = null,
) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    val clickable = if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = AhaSize.touchTarget)
                .then(clickable)
                .padding(vertical = AhaSpace.md)
                .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AhaSpace.lg),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
        if (onClick != null) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(AhaSize.iconSm),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun SectionCard(
    title: String,
    trailing: String? = null,
    action: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(AhaRadius.card),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(start = AhaSpace.lg, end = AhaSpace.lg, top = AhaSpace.lg)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = AhaSpace.sm),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                trailing?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                action?.invoke()
            }
            content()
        }
    }
}

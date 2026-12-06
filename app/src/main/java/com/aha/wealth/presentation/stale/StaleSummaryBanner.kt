package com.aha.wealth.presentation.stale

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.stale.StaleSummary
import com.aha.wealth.presentation.asset.AssetFormat

/** Light warning background of the S0 banner, as the plan of F-008 sets it. */
private const val BACKGROUND_ALPHA = 0.12f

/**
 * F-008, S0: "**{n} tài sản** số liệu cũ · {x,x}% tổng tài sản" under the total card. The whole banner is one button
 * that opens the quick update, read by screen readers as one sentence.
 */
@Composable
fun StaleSummaryBanner(
    summary: StaleSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val warning = AhaTheme.extendedColors.warning
    val percent = AssetFormat.percent(summary.percent)
    val label = stringResource(R.string.stale_summary_label, summary.count, percent)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = AhaSize.touchTarget)
                .clip(RoundedCornerShape(AhaRadius.card))
                .background(warning.copy(alpha = BACKGROUND_ALPHA))
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { contentDescription = label }
                .padding(horizontal = AhaSpace.lg, vertical = AhaSpace.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AhaSpace.md),
    ) {
        Icon(Icons.Filled.Warning, contentDescription = null, tint = warning)
        Text(
            text =
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(stringResource(R.string.stale_summary_count, summary.count))
                    }
                    append(stringResource(R.string.stale_summary_rest, percent))
                },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

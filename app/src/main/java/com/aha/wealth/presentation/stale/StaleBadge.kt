package com.aha.wealth.presentation.stale

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTheme

/**
 * F-008: "Số liệu cũ {N} ngày" under an asset row's details, in the warning colour with its icon so it does not rely on
 * colour alone. The row merges it into its own label for screen readers.
 */
@Composable
fun StaleBadge(
    days: Int,
    modifier: Modifier = Modifier,
) {
    val color = AhaTheme.extendedColors.warning
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AhaSpace.xs),
    ) {
        Icon(
            painterResource(R.drawable.ic_warning),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(AhaSize.iconSm),
        )
        Text(
            text = stringResource(R.string.stale_badge, days),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = color,
        )
    }
}

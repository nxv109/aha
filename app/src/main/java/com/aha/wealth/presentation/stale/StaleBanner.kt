package com.aha.wealth.presentation.stale

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTheme

/**
 * F-008, S7: a card outlined in the warning colour under the value of a stale asset. It has no button of its own: the
 * update button of F-006 sits right under it. Screen readers read the title and the body as one.
 */
@Composable
fun StaleBanner(
    days: Int,
    modifier: Modifier = Modifier,
) {
    val warning = AhaTheme.extendedColors.warning
    OutlinedCard(
        modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(AhaRadius.card),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(warning)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AhaSpace.lg, vertical = AhaSpace.md),
            horizontalArrangement = Arrangement.spacedBy(AhaSpace.md),
        ) {
            Icon(Icons.Filled.Warning, contentDescription = null, tint = warning)
            Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.xxs)) {
                Text(
                    text = stringResource(R.string.stale_banner_title, days),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = warning,
                )
                Text(
                    text = stringResource(R.string.stale_banner_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

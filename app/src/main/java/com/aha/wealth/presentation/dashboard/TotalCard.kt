package com.aha.wealth.presentation.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AmountHero
import com.aha.wealth.core.designsystem.MoneyText
import com.aha.wealth.domain.dashboard.Dashboard
import com.aha.wealth.presentation.asset.AssetFormat

/** D1 and D2: "Tổng tài sản", the total and the date of the newest current valuation. */
@Composable
internal fun TotalCard(dashboard: Dashboard) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(AhaRadius.card),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(AhaSpace.cardPadding).semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(AhaSpace.xs),
        ) {
            Text(
                text = stringResource(R.string.dashboard_total),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            MoneyText(amount = dashboard.total, style = AmountHero)
            dashboard.lastValuationDate?.let {
                Text(
                    text = stringResource(R.string.dashboard_updated, AssetFormat.date(it)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

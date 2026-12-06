package com.aha.wealth.presentation.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSpace

/** S0 with no tracked asset; [stoppedOnly] when every asset has been stopped. */
@Composable
internal fun DashboardEmpty(
    stoppedOnly: Boolean,
    onAddAsset: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = AhaSpace.xl),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.lg, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text =
                stringResource(
                    if (stoppedOnly) R.string.dashboard_empty_stopped_title else R.string.asset_list_empty_title,
                ),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.dashboard_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onAddAsset) { Text(stringResource(R.string.asset_add_first)) }
    }
}

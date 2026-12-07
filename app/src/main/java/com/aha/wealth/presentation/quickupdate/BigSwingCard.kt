package com.aha.wealth.presentation.quickupdate

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.rememberMoneyFormatter
import com.aha.wealth.domain.quickupdate.BigSwing
import com.aha.wealth.presentation.asset.AssetFormat

data class BigSwingActions(
    val onRecord: (BigSwing) -> Unit = {},
    val onUndo: (assetId: String) -> Unit = {},
    val onDismiss: (assetId: String) -> Unit = {},
)

/** S9's "Giá trị thay đổi lớn": one row per swing not dismissed; nothing when none is left. */
@Composable
internal fun BigSwingCard(
    swings: List<BigSwing>,
    statuses: Map<String, SwingStatus>,
    actions: BigSwingActions,
) {
    val shown = swings.filter { statuses[it.assetId] != SwingStatus.Dismissed }
    if (shown.isEmpty()) return
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(AhaRadius.card),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(AhaSpace.cardPadding), verticalArrangement = Arrangement.spacedBy(AhaSpace.sm)) {
            Text(
                stringResource(R.string.big_swing_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(R.string.big_swing_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            shown.forEach { swing ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SwingRow(swing, statuses[swing.assetId] as? SwingStatus.Recorded, actions)
            }
        }
    }
}

@Composable
private fun SwingRow(
    swing: BigSwing,
    recorded: SwingStatus.Recorded?,
    actions: BigSwingActions,
) {
    val money = rememberMoneyFormatter()
    val rise = swing.change.signum() > 0
    val amount = money(swing.change.abs())
    Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.xs)) {
        Text(swing.assetName, style = MaterialTheme.typography.titleSmall)
        Text(
            stringResource(
                R.string.big_swing_change,
                money(swing.before),
                money(swing.after),
                (if (rise) "+" else "−") + AssetFormat.percent(swing.percent.abs()),
            ),
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm), verticalAlignment = Alignment.CenterVertically) {
            if (recorded != null) {
                Text(
                    stringResource(
                        if (rise) R.string.big_swing_recorded_in else R.string.big_swing_recorded_out,
                        amount,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = { actions.onUndo(swing.assetId) },
                ) { Text(stringResource(R.string.big_swing_undo)) }
            } else {
                OutlinedButton(onClick = { actions.onRecord(swing) }) {
                    Text(
                        stringResource(
                            if (rise) R.string.big_swing_record_in else R.string.big_swing_record_out,
                            amount,
                        ),
                    )
                }
                TextButton(onClick = { actions.onDismiss(swing.assetId) }) {
                    Text(stringResource(R.string.big_swing_dismiss))
                }
            }
        }
    }
}

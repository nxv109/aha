package com.aha.wealth.presentation.asset.form

import androidx.activity.compose.BackHandler
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.aha.wealth.R
import com.aha.wealth.core.common.NameNormalizer
import com.aha.wealth.core.designsystem.AhaDoneLayout
import com.aha.wealth.core.designsystem.rememberMoneyFormatter
import java.math.BigDecimal

/** S6d "Đã thêm tài sản": the asset just saved and the new total; back leaves the whole flow. */
@Composable
internal fun AddAssetDone(
    state: AssetFormUiState,
    onOverview: () -> Unit,
    onAddAnother: () -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onLeave)
    val money = rememberMoneyFormatter()
    val value = state.addedValue ?: BigDecimal.ZERO
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    AhaDoneLayout(
        title = stringResource(R.string.asset_added_title),
        subtitle = {
            Text(
                text =
                    stringResource(
                        R.string.asset_added_line,
                        NameNormalizer.displayName(state.draft.name),
                        money(value),
                    ),
                style = MaterialTheme.typography.bodyLarge,
                color = muted,
                textAlign = TextAlign.Center,
            )
        },
        primaryLabel = stringResource(R.string.asset_added_overview),
        onPrimary = onOverview,
        secondaryLabel = stringResource(R.string.asset_added_another),
        onSecondary = onAddAnother,
        modifier = modifier,
    ) {
        Text(stringResource(R.string.asset_added_total), style = MaterialTheme.typography.bodySmall, color = muted)
        Text(money((state.totalBefore ?: BigDecimal.ZERO) + value), style = MaterialTheme.typography.headlineSmall)
        val shares = state.goals.percents
        Text(
            text =
                if (shares.isEmpty()) {
                    stringResource(R.string.asset_added_no_goal)
                } else {
                    stringResource(R.string.asset_added_goals, shares.values.sum(), shares.size)
                },
            style = MaterialTheme.typography.bodySmall,
            color = muted,
        )
    }
}

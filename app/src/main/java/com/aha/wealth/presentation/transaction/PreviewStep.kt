package com.aha.wealth.presentation.transaction

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaStepScaffold
import com.aha.wealth.core.designsystem.StepProgress
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.presentation.asset.AssetFormat
import com.aha.wealth.presentation.asset.labelRes

/**
 * TX-S2 "Xem trước tác động", step 3/3 (F-013 rev 3): what will be recorded, how it counts (T5, T6) and T7's
 * switch, off at first. Nothing is stored before "Ghi giao dịch"; the value of an asset never moves by itself (D-1).
 */
@Composable
internal fun PreviewStep(
    state: RecordTransactionState,
    onBack: () -> Unit,
    onApplyFollowUpChange: (Boolean) -> Unit,
    onRecord: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val type = state.draft.type ?: return
    val asset = state.asset ?: return
    val typeName = stringResource(type.labelRes)
    AhaStepScaffold(
        title = stringResource(R.string.transaction_preview_title),
        onNavigate = onBack,
        modifier = modifier,
        progress = StepProgress(stringResource(R.string.transaction_step, 3), step = 3, count = 3),
        bottomBar = {
            Button(
                onClick = onRecord,
                enabled = !state.saving,
                modifier = Modifier.fillMaxWidth().heightIn(min = AhaSize.buttonHeight),
            ) { Text(stringResource(R.string.transaction_preview_record)) }
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(start = AhaSpace.screenPadding, end = AhaSpace.screenPadding, bottom = AhaSpace.xl),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.lg),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.xxs)) {
                Text(
                    text = AssetFormat.date(state.draft.date),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val target = state.target
                Text(
                    text =
                        if (type == TransactionType.TRANSFER && target != null) {
                            stringResource(
                                R.string.transaction_preview_transfer,
                                typeName,
                                asset.asset.name,
                                target.name,
                            )
                        } else {
                            stringResource(R.string.transaction_preview_headline, typeName, asset.asset.name)
                        },
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            TransactionCard(state, type)
            FlowBox(state)
            state.followUp?.let { FollowUpSwitch(it, asset.asset.unit, state.applyFollowUp, onApplyFollowUpChange) }
            Text(
                text = stringResource(R.string.transaction_footer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

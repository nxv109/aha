package com.aha.wealth.presentation.transaction

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaStepScaffold
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.core.designsystem.AmountKeypadHost
import com.aha.wealth.core.designsystem.StepNavigation
import com.aha.wealth.core.designsystem.StepProgress
import com.aha.wealth.core.designsystem.commitAmountsThen
import com.aha.wealth.core.designsystem.rememberMoneyFormatter
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.presentation.asset.AssetFormat
import com.aha.wealth.presentation.asset.categoryColor
import com.aha.wealth.presentation.asset.form.DateField
import com.aha.wealth.presentation.asset.form.DiscardDialog
import com.aha.wealth.presentation.asset.form.ValuationDatePicker
import com.aha.wealth.presentation.asset.labelRes
import java.time.LocalDate

data class RecordTransactionActions(
    val onChangeAsset: () -> Unit = {},
    val onPickTarget: () -> Unit = {},
    val onTypeChange: (TransactionType) -> Unit = {},
    val onDateChange: (LocalDate) -> Unit = {},
    val onQuantityChange: (String) -> Unit = {},
    val onUnitPriceChange: (String) -> Unit = {},
    val onFeeChange: (String) -> Unit = {},
    val onAmountChange: (String) -> Unit = {},
    val onExternalMoneyChange: (Boolean) -> Unit = {},
    val onNoteChange: (String) -> Unit = {},
    val onSave: () -> Unit = {},
    val onPreview: () -> Unit = {},
    val onBack: () -> Unit = {},
    val onConfirmDiscard: () -> Unit = {},
    val onDismissDiscard: () -> Unit = {},
)

/**
 * TX-S1 "Chi tiết giao dịch", step 2/3 of a new transaction, or "Sửa giao dịch". A log entry only; it never changes
 * a valuation (D-1).
 */
@Composable
fun RecordTransactionScreen(
    state: RecordTransactionState,
    actions: RecordTransactionActions,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = actions.onBack)
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    AmountKeypadHost(modifier.fillMaxSize()) {
        AhaStepScaffold(
            title =
                stringResource(
                    if (state.isEdit) R.string.transaction_edit_title else R.string.transaction_details_title,
                ),
            onNavigate = actions.onBack,
            progress = if (state.isEdit) null else StepProgress(stringResource(R.string.transaction_step, 2), 2, 3),
            navigation = if (state.assetLocked) StepNavigation.CLOSE else StepNavigation.BACK,
            bottomBar = {
                Button(
                    onClick = commitAmountsThen(if (state.isEdit) actions.onSave else actions.onPreview),
                    enabled = !state.saving,
                    modifier = Modifier.fillMaxWidth().heightIn(min = AhaSize.buttonHeight),
                ) {
                    Text(
                        stringResource(
                            if (state.isEdit) R.string.transaction_save else R.string.transaction_preview_title,
                        ),
                    )
                }
            },
        ) { padding ->
            if (state.loading) return@AhaStepScaffold
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(start = AhaSpace.screenPadding, end = AhaSpace.screenPadding, bottom = AhaSpace.lg),
                verticalArrangement = Arrangement.spacedBy(AhaSpace.sm),
            ) {
                state.asset?.let { AssetCard(it, onChange = actions.onChangeAsset.takeUnless { state.assetLocked }) }
                TypeChips(state, actions.onTypeChange)
                DateField(
                    date = state.draft.date,
                    error = state.errors.message(TransactionField.DATE),
                    onClick = { pickingDate = true },
                    label = stringResource(R.string.transaction_date),
                    hint = null,
                )
                when (state.draft.type) {
                    null -> Unit
                    TransactionType.BUY, TransactionType.SELL -> TradeFields(state, actions)
                    else -> AmountFields(state, actions)
                }
                CostLine(state)
                NoteField(state, actions.onNoteChange)
                Text(
                    text = stringResource(R.string.transaction_footer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    if (pickingDate) {
        ValuationDatePicker(
            date = state.draft.date,
            today = state.today,
            onPick = actions.onDateChange,
            onDismiss = { pickingDate = false },
        )
    }
    if (state.showDiscard) DiscardDialog(actions.onConfirmDiscard, actions.onDismissDiscard)
}

/** The asset of TX-S1: its group's dot, name and holding; "Đổi" goes back to TX-S0 when it was picked there. */
@Composable
private fun AssetCard(
    chosen: TransactionAsset,
    onChange: (() -> Unit)?,
) {
    val money = rememberMoneyFormatter()
    val quantity = chosen.current.quantity
    val unit = chosen.asset.unit
    val holding =
        if (quantity != null && unit != null) {
            stringResource(
                R.string.transaction_asset_quantity,
                AssetFormat.quantity(quantity),
                stringResource(unit.labelRes),
                money(chosen.current.value),
            )
        } else {
            stringResource(R.string.transaction_asset_balance, money(chosen.current.value))
        }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(bottom = AhaSpace.sm)
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(AhaRadius.card))
                .padding(start = AhaSpace.cardPadding, end = AhaSpace.sm, top = AhaSpace.md, bottom = AhaSpace.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AhaSpace.md),
    ) {
        Box(Modifier.size(AhaSize.iconSm / 2).background(categoryColor(chosen.asset.categoryId), CircleShape))
        Column(Modifier.weight(1f)) {
            Text(chosen.asset.name, style = MaterialTheme.typography.titleSmall)
            Text(
                holding,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (onChange != null) {
            TextButton(onClick = onChange) {
                Text(stringResource(R.string.transaction_change_asset), color = AhaTheme.extendedColors.accentText)
            }
        }
    }
}

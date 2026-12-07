package com.aha.wealth.presentation.transaction

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.rememberEnteredMoneyFormatter
import com.aha.wealth.core.designsystem.rememberMoneyFormatter
import com.aha.wealth.domain.transaction.FollowUpValuation
import com.aha.wealth.presentation.asset.AssetFormat
import com.aha.wealth.presentation.asset.labelRes

/** T7: "Cập nhật số lượng thành {X}?" or "Cập nhật giá trị thành {Y}?"; the numbers come from what was just typed (H6). */
@Composable
fun FollowUpDialog(
    offer: FollowUpOffer,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val money = rememberEnteredMoneyFormatter()
    val date = AssetFormat.date(offer.valuation.date)
    val (title, text) =
        when (val valuation = offer.valuation) {
            is FollowUpValuation.Quantity -> {
                val quantity = AssetFormat.quantity(valuation.quantity)
                val unit = offer.unit?.let { stringResource(it.labelRes) }.orEmpty()
                stringResource(R.string.follow_up_quantity_title, quantity, unit) to
                    stringResource(
                        R.string.follow_up_quantity_text,
                        date,
                        quantity,
                        money(valuation.unitPrice),
                        money(valuation.value),
                    )
            }

            is FollowUpValuation.Value -> {
                stringResource(R.string.follow_up_value_title, money(valuation.value)) to
                    stringResource(R.string.follow_up_value_text, date)
            }
        }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.follow_up_update)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.follow_up_decline)) } },
    )
}

/** The snackbar text of [message]. */
@Composable
fun followUpMessageText(message: FollowUpMessage): String =
    when (message) {
        is FollowUpMessage.Recorded -> {
            stringResource(R.string.transaction_recorded, stringResource(message.type.labelRes), message.assetName)
        }

        is FollowUpMessage.ValuationSaved -> {
            stringResource(
                R.string.valuation_saved,
                rememberMoneyFormatter()(message.value),
                AssetFormat.date(message.date),
            )
        }
    }

/** What follows a transaction TX-S1 recorded from a screen without its own snackbar handling (S0): message and T7. */
@Composable
fun TransactionFollowUp(
    recordedTransactionId: String?,
    onRecordedHandled: () -> Unit,
    snackbar: SnackbarHostState,
    viewModel: TransactionFollowUpViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(recordedTransactionId) {
        recordedTransactionId?.let {
            viewModel.onRecorded(it)
            onRecordedHandled()
        }
    }
    val text = state.message?.let { followUpMessageText(it) }
    LaunchedEffect(state.message) {
        if (text != null) {
            snackbar.showSnackbar(text)
            viewModel.onMessageShown()
        }
    }
    state.offer?.let { FollowUpDialog(it, viewModel::confirm, viewModel::dismiss) }
}

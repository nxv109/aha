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

/**
 * T7: "Cập nhật số lượng thành {X}?" or "Cập nhật giá trị thành {Y}?"; for a backfilled transaction, whether the
 * current valuation already holds it. The numbers come from what was just typed (H6).
 */
@Composable
fun FollowUpDialog(
    offer: FollowUpOffer,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val money = rememberEnteredMoneyFormatter()
    val date = AssetFormat.date(offer.valuation.date)
    val unit = offer.unit?.let { stringResource(it.labelRes) }.orEmpty()
    val replaces = offer.valuation.replaces
    val (title, text) =
        when (val valuation = offer.valuation) {
            is FollowUpValuation.Quantity -> {
                val quantity = AssetFormat.quantity(valuation.quantity)
                val price = money(valuation.unitPrice)
                val sum = money(valuation.value)
                if (replaces == null) {
                    stringResource(R.string.follow_up_quantity_title, quantity, unit) to
                        stringResource(R.string.follow_up_quantity_text, date, quantity, price, sum)
                } else {
                    val held = replaces.quantity?.let(AssetFormat::quantity).orEmpty()
                    stringResource(R.string.follow_up_backfill_quantity_title) to
                        stringResource(
                            R.string.follow_up_backfill_quantity_text,
                            date,
                            held,
                            unit,
                            quantity,
                            price,
                            sum,
                        )
                }
            }

            is FollowUpValuation.Value -> {
                if (replaces == null) {
                    stringResource(R.string.follow_up_value_title, money(valuation.value)) to
                        stringResource(R.string.follow_up_value_text, date)
                } else {
                    stringResource(R.string.follow_up_backfill_value_title) to
                        stringResource(
                            R.string.follow_up_backfill_value_text,
                            date,
                            money(replaces.value),
                            money(valuation.value),
                        )
                }
            }
        }
    val (confirm, decline) =
        if (replaces == null) {
            R.string.follow_up_update to R.string.follow_up_decline
        } else {
            R.string.follow_up_backfill_add to R.string.follow_up_backfill_decline
        }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(decline)) } },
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

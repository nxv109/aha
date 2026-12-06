package com.aha.wealth.presentation.quickupdate

import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.input.ImeAction
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.quickupdate.RowEntry
import com.aha.wealth.presentation.asset.form.AssetField

/** One number field of S8: the amount (index 0), or the quantity (0) and the price (1) of a row. */
internal data class FieldKey(
    val assetId: String,
    val index: Int,
)

/** The fields in screen order; locked and unchanged rows have none (S8, "Tiếp"). */
internal fun QuickUpdateUiState.Editing.fieldOrder(): List<FieldKey> =
    cards.flatMap { it.rows }.filter { !it.locked && it.entry != RowEntry.Unchanged }.flatMap { state ->
        val id = state.row.asset.id
        if (state.row.asset.valuationMethod == ValuationMethod.QUANTITY_PRICE) {
            listOf(FieldKey(id, 0), FieldKey(id, 1))
        } else {
            listOf(FieldKey(id, 0))
        }
    }

/** U9: the first field, in screen order, whose number is wrong. */
internal fun QuickUpdateUiState.Editing.firstErrorField(): FieldKey? {
    val rows = cards.flatMap { it.rows }.associateBy { it.row.asset.id }
    return fieldOrder().firstOrNull { key ->
        val state = rows.getValue(key.assetId)
        val field =
            when {
                state.row.asset.valuationMethod == ValuationMethod.TOTAL_VALUE -> AssetField.AMOUNT
                key.index == 0 -> AssetField.QUANTITY
                else -> AssetField.PRICE
            }
        state.errors.hasErrorOn(field)
    }
}

/** "Tiếp" moves to the next field in [order]; the last field shows "Xong" and runs [onDone]. */
internal class FieldFocus(
    private val order: List<FieldKey>,
    private val requesters: MutableMap<FieldKey, FocusRequester>,
    private val onDone: () -> Unit,
) {
    fun requester(key: FieldKey): FocusRequester = requesters.getOrPut(key) { FocusRequester() }

    fun imeAction(key: FieldKey): ImeAction = if (order.lastOrNull() == key) ImeAction.Done else ImeAction.Next

    fun next(key: FieldKey) {
        val next = order.getOrNull(order.indexOf(key) + 1)
        if (next == null) onDone() else requester(next).requestFocus()
    }
}

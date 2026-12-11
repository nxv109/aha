package com.aha.wealth.presentation.history

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.domain.transaction.TransactionPeriod

internal const val HISTORY_FILTER_ICON_TAG = "history-filter-icon"

/** The search ("Tìm giao dịch") and the "Lọc" / "Lọc · {N}" button beside it. */
@Composable
internal fun SearchAndFilter(
    search: String,
    filterCount: Int,
    onSearchChange: (String) -> Unit,
    onOpenFilter: () -> Unit,
) {
    val searchLabel = stringResource(R.string.transaction_history_search)
    Row(horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = search,
            onValueChange = onSearchChange,
            placeholder = { Text(stringResource(R.string.transaction_history_search_hint)) },
            leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(AhaRadius.full),
            // The hint shows while the field is empty; the name goes to screen readers.
            modifier = Modifier.weight(1f).semantics { contentDescription = searchLabel },
        )
        // Filled while a choice is on, as in the prototype; the count also goes to screen readers.
        val active = filterCount > 0
        val description =
            if (active) {
                stringResource(R.string.transaction_filter_description, filterCount)
            } else {
                stringResource(R.string.transaction_filter_title)
            }
        OutlinedButton(
            onClick = onOpenFilter,
            modifier = Modifier.height(AhaSize.inputHeight).semantics { contentDescription = description },
            colors = if (active) ButtonDefaults.buttonColors() else ButtonDefaults.outlinedButtonColors(),
            // M3's outlined-button width with the colour pinned to `outline`, the same as the search field beside it.
            border =
                if (active) {
                    null
                } else {
                    ButtonDefaults
                        .outlinedButtonBorder(
                            enabled = true,
                        ).copy(brush = SolidColor(MaterialTheme.colorScheme.outline))
                },
        ) {
            Icon(
                painterResource(R.drawable.ic_filter_list),
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.IconSize).testTag(HISTORY_FILTER_ICON_TAG),
            )
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            Text(
                if (active) {
                    stringResource(R.string.transaction_filter_count, filterCount)
                } else {
                    stringResource(R.string.transaction_filter)
                },
            )
        }
    }
}

@Composable
internal fun PeriodChips(
    selected: TransactionPeriod,
    onSelect: (TransactionPeriod) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm),
    ) {
        TransactionPeriod.entries.forEach { period ->
            FilterChip(
                selected = period == selected,
                onClick = { onSelect(period) },
                label = { Text(stringResource(period.labelRes)) },
            )
        }
    }
}

private val TransactionPeriod.labelRes: Int
    get() =
        when (this) {
            TransactionPeriod.THIS_MONTH -> R.string.transaction_period_this_month
            TransactionPeriod.THREE_MONTHS -> R.string.transaction_period_three_months
            TransactionPeriod.THIS_YEAR -> R.string.transaction_period_this_year
            TransactionPeriod.ALL -> R.string.transaction_period_all
        }

/** "Tài sản: {tên}" from S7's "Xem tất cả", with its remove button. */
@Composable
internal fun AssetChip(
    name: String,
    onClear: () -> Unit,
) {
    InputChip(
        selected = true,
        onClick = onClear,
        label = { Text(stringResource(R.string.transaction_history_asset_chip, name)) },
        trailingIcon = {
            Icon(
                painterResource(R.drawable.ic_close),
                contentDescription = stringResource(R.string.transaction_history_asset_chip_remove),
                modifier = Modifier.size(InputChipDefaults.IconSize),
            )
        },
    )
}

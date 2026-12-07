package com.aha.wealth.presentation.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.domain.platform.Platform
import com.aha.wealth.domain.transaction.TransactionQuery
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.presentation.transaction.labelRes

data class TransactionFilterActions(
    val onTypeChange: (TransactionType?) -> Unit = {},
    val onPlatformChange: (platformId: String?) -> Unit = {},
    val onReset: () -> Unit = {},
    val onDone: () -> Unit = {},
)

/** "Lọc giao dịch": a choice applies at once; "Xem {N} giao dịch" only closes the sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionFilterSheet(
    query: TransactionQuery,
    platforms: List<Platform>,
    count: Int,
    actions: TransactionFilterActions,
) {
    ModalBottomSheet(
        onDismissRequest = actions.onDone,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = AhaRadius.bottomSheet, topEnd = AhaRadius.bottomSheet),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        TransactionFilterContent(query, platforms, count, actions)
    }
}

/** [platforms] are those the period's transactions touch. */
@Composable
internal fun TransactionFilterContent(
    query: TransactionQuery,
    platforms: List<Platform>,
    count: Int,
    actions: TransactionFilterActions,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AhaSpace.screenPadding)
                .padding(bottom = AhaSpace.lg),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.lg),
    ) {
        Text(
            stringResource(R.string.transaction_filter_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        ChoiceGroup(
            title = stringResource(R.string.transaction_type),
            options = TransactionType.entries.map { it to stringResource(it.labelRes) },
            selected = query.type,
            onSelect = actions.onTypeChange,
        )
        ChoiceGroup(
            title = stringResource(R.string.transaction_detail_platform),
            options = platforms.map { it.id to it.name },
            selected = query.platformId,
            onSelect = actions.onPlatformChange,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm)) {
            OutlinedButton(onClick = actions.onReset, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.transaction_filter_reset))
            }
            Button(onClick = actions.onDone, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.transaction_filter_show, count))
            }
        }
    }
}

/** "Tất cả" (null) then each option; one is always selected. */
@Composable
private fun <T> ChoiceGroup(
    title: String,
    options: List<Pair<T, String>>,
    selected: T?,
    onSelect: (T?) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.sm)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm)) {
            FilterChip(
                selected = selected == null,
                onClick = { onSelect(null) },
                label = { Text(stringResource(R.string.transaction_filter_all)) },
            )
            options.forEach { (value, label) ->
                FilterChip(selected = value == selected, onClick = { onSelect(value) }, label = { Text(label) })
            }
        }
    }
}

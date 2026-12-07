package com.aha.wealth.presentation.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.domain.transaction.TransactionHistory
import com.aha.wealth.domain.transaction.TransactionPeriod

data class HistoryActions(
    val onSearchChange: (String) -> Unit = {},
    val onPeriodChange: (TransactionPeriod) -> Unit = {},
    val onClearAll: () -> Unit = {},
    val filter: TransactionFilterActions = TransactionFilterActions(),
    val onEdit: (transactionId: String) -> Unit = {},
    val onCancel: (transactionId: String) -> Unit = {},
    val onCanceledShown: () -> Unit = {},
    val onClearAsset: () -> Unit = {},
)

/** H-S1: the transaction history tab. [canceled]: a cancel just went through, for "Đã huỷ giao dịch". */
@Composable
fun HistoryScreen(
    state: HistoryUiState,
    search: String,
    actions: HistoryActions,
    modifier: Modifier = Modifier,
    canceled: Boolean = false,
) {
    val snackbar = remember { SnackbarHostState() }
    val canceledText = stringResource(R.string.transaction_canceled_message)
    LaunchedEffect(canceled) {
        if (canceled) {
            snackbar.showSnackbar(canceledText)
            actions.onCanceledShown()
        }
    }
    var filterOpen by rememberSaveable { mutableStateOf(false) }
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    Box(modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = AhaSpace.screenPadding),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.md),
        ) {
            Text(
                stringResource(R.string.tab_history),
                style = MaterialTheme.typography.titleLarge,
                modifier =
                    Modifier
                        .heightIn(
                            min = AhaSize.touchTarget,
                        ).padding(top = AhaSpace.md)
                        .semantics { heading() },
            )
            val loaded = state as? HistoryUiState.Loaded ?: return@Column
            if (!loaded.history.hasAny) {
                NoTransactions()
                return@Column
            }
            SearchAndFilter(search, loaded.query.filterCount, actions.onSearchChange) { filterOpen = true }
            loaded.assetName?.let { AssetChip(it, actions.onClearAsset) }
            PeriodChips(loaded.query.period, actions.onPeriodChange)
            if (loaded.history.months.isEmpty()) {
                NoMatch(actions.onClearAll)
            } else {
                Months(loaded.history) { openId = it }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(AhaSpace.lg))
    }
    val loaded = state as? HistoryUiState.Loaded ?: return
    if (filterOpen) {
        TransactionFilterSheet(
            loaded.query,
            loaded.history.platforms,
            loaded.history.count,
            actions.filter.copy(onDone = { filterOpen = false }),
        )
    }
    loaded.history.months
        .firstNotNullOfOrNull { month ->
            month.rows.find { it.transaction.id == openId }
        }?.let { row ->
            TransactionDetailSheet(
                row,
                onEdit = {
                    openId = null
                    actions.onEdit(it)
                },
                onCancel = {
                    openId = null
                    actions.onCancel(it)
                },
                onDismiss = { openId = null },
            )
        }
}

@Composable
private fun Months(
    history: TransactionHistory,
    onOpen: (transactionId: String) -> Unit,
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = AhaSpace.lg),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.cardGap),
    ) {
        items(history.months, key = { it.month.toString() }) { TransactionMonthCard(it, onOpen) }
    }
}

@Composable
private fun NoTransactions() {
    EmptyMessage(R.string.transaction_history_empty_title) {
        Text(
            stringResource(R.string.transaction_history_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun NoMatch(onClearAll: () -> Unit) {
    EmptyMessage(R.string.transaction_history_no_match) {
        OutlinedButton(onClick = onClearAll) { Text(stringResource(R.string.transaction_history_clear)) }
    }
}

@Composable
private fun EmptyMessage(
    title: Int,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = AhaSpace.xl, vertical = AhaSpace.xxl),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        content()
    }
}

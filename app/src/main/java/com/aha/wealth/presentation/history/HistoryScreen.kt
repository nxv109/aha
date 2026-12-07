package com.aha.wealth.presentation.history

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.domain.transaction.TransactionHistory
import com.aha.wealth.domain.transaction.TransactionPeriod

data class HistoryActions(
    val onSearchChange: (String) -> Unit = {},
    val onPeriodChange: (TransactionPeriod) -> Unit = {},
    val onClearAll: () -> Unit = {},
)

@Composable
fun HistoryRoute(viewModel: HistoryViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val search by viewModel.search.collectAsStateWithLifecycle()
    HistoryScreen(
        state,
        search,
        HistoryActions(viewModel::onSearchChange, viewModel::onPeriodChange, viewModel::clearAll),
    )
}

/** H-S1: the transaction history tab. */
@Composable
fun HistoryScreen(
    state: HistoryUiState,
    search: String,
    actions: HistoryActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxSize().padding(horizontal = AhaSpace.screenPadding),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.md),
    ) {
        Text(
            stringResource(R.string.tab_history),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.heightIn(min = AhaSize.touchTarget).padding(top = AhaSpace.md).semantics { heading() },
        )
        val loaded = state as? HistoryUiState.Loaded ?: return@Column
        if (!loaded.history.hasAny) {
            NoTransactions()
            return@Column
        }
        SearchField(search, actions.onSearchChange)
        PeriodChips(loaded.query.period, actions.onPeriodChange)
        if (loaded.history.months.isEmpty()) {
            NoMatch(actions.onClearAll)
        } else {
            Months(loaded.history)
        }
    }
}

@Composable
private fun SearchField(
    search: String,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = search,
        onValueChange = onChange,
        label = { Text(stringResource(R.string.transaction_history_search)) },
        placeholder = { Text(stringResource(R.string.transaction_history_search_hint)) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(AhaRadius.input),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun PeriodChips(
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

@Composable
private fun Months(history: TransactionHistory) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = AhaSpace.lg),
        verticalArrangement = Arrangement.spacedBy(AhaSpace.cardGap),
    ) {
        items(history.months, key = { it.month.toString() }) { TransactionMonthCard(it) }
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

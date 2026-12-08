package com.aha.wealth.presentation.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace

/** The two parts of the history tab; the chosen one is kept by [HistoryViewModel]. */
enum class HistorySection { TRANSACTIONS, REPORTS }

/** The history tab: its title, the "Giao dịch" | "Báo cáo" switch, always shown, then the chosen section. */
@Composable
fun HistoryTab(
    section: HistorySection,
    onSectionChange: (HistorySection) -> Unit,
    transactions: @Composable () -> Unit,
    reports: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(AhaSpace.md)) {
        Column(
            Modifier.padding(horizontal = AhaSpace.screenPadding),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.md),
        ) {
            Text(
                stringResource(R.string.tab_history),
                style = MaterialTheme.typography.titleLarge,
                modifier =
                    Modifier
                        .heightIn(min = AhaSize.touchTarget)
                        .padding(top = AhaSpace.md)
                        .semantics { heading() },
            )
            SectionSwitch(section, onSectionChange)
        }
        Box(Modifier.weight(1f)) {
            when (section) {
                HistorySection.TRANSACTIONS -> transactions()
                HistorySection.REPORTS -> reports()
            }
        }
    }
}

@Composable
private fun SectionSwitch(
    section: HistorySection,
    onSectionChange: (HistorySection) -> Unit,
) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        HistorySection.entries.forEachIndexed { index, item ->
            SegmentedButton(
                selected = section == item,
                onClick = { onSectionChange(item) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = HistorySection.entries.size),
                label = { Text(stringResource(item.labelRes)) },
            )
        }
    }
}

private val HistorySection.labelRes: Int
    get() =
        when (this) {
            HistorySection.TRANSACTIONS -> R.string.history_section_transactions
            HistorySection.REPORTS -> R.string.history_section_reports
        }

package com.aha.wealth.presentation.history.report

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.domain.report.MonthlyCashFlow
import java.time.format.DateTimeFormatter

private val monthYear = DateTimeFormatter.ofPattern("MM/yyyy")

/** "Xem từng tháng": every month of the period, newest first, so each bar of the chart can be read back. */
@Composable
internal fun CashFlowMonthList(months: List<MonthlyCashFlow>) {
    val signed = rememberSignedMoney()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AhaSpace.xs)) {
        months.reversed().forEach { month ->
            val label = month.month.format(monthYear)
            val text =
                if (month.deposits.signum() == 0 && month.withdrawals.signum() == 0) {
                    stringResource(R.string.report_month_none, label)
                } else {
                    stringResource(
                        R.string.report_month_line,
                        label,
                        signed(month.deposits),
                        signed(month.withdrawals.negate()),
                        signed(month.net),
                    )
                }
            Text(text, style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"))
        }
    }
}

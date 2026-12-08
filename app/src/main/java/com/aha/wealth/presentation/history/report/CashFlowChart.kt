package com.aha.wealth.presentation.history.report

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.core.designsystem.AmountVisibility
import com.aha.wealth.core.designsystem.LocalAmountVisibility
import com.aha.wealth.core.designsystem.rememberMoneyFormatter
import com.aha.wealth.domain.report.CashFlowReport

/**
 * H-S2's two-way bar chart: each month's deposits above the axis in `primary`, withdrawals below it in
 * `accentText` (Aha's `secondary` equals `primary`; bronze `tertiary` is under 3:1 on a light card), scaled to the period's largest. Not tappable; every number is in
 * "Xem từng tháng".
 */
@Composable
internal fun CashFlowChart(report: CashFlowReport) {
    val bars = CashFlowChartModel.of(report.months)
    val depositColor = MaterialTheme.colorScheme.primary
    val withdrawalColor = AhaTheme.extendedColors.accentText
    val axisColor = MaterialTheme.colorScheme.outlineVariant
    val description = description(report)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AhaSpace.xs)) {
        Canvas(Modifier.fillMaxWidth().height(AhaSize.chartHeight).semantics { contentDescription = description }) {
            val gap = AhaSpace.sm.toPx()
            val barWidth = (size.width - gap * (bars.size - 1)) / bars.size
            val half = size.height / 2
            val corner = CornerRadius(AhaRadius.xs.toPx())
            bars.forEachIndexed { index, bar ->
                val left = index * (barWidth + gap)
                if (bar.depositHeight > 0f) {
                    val height = half * bar.depositHeight
                    drawRoundRect(depositColor, Offset(left, half - height), Size(barWidth, height), corner)
                }
                if (bar.withdrawalHeight > 0f) {
                    drawRoundRect(
                        withdrawalColor,
                        Offset(left, half),
                        Size(barWidth, half * bar.withdrawalHeight),
                        corner,
                    )
                }
            }
            drawLine(axisColor, Offset(0f, half), Offset(size.width, half), AhaSize.chartStroke.toPx() / 2)
        }
        Row(Modifier.clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm)) {
            bars.forEach {
                Text(
                    it.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    softWrap = false,
                    // "01/27" is wider than a twelfth of the card: centred on its bar, never broken over two lines.
                    modifier = Modifier.weight(1f).wrapContentWidth(unbounded = true),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(AhaSpace.lg)) {
            Legend(depositColor, stringResource(R.string.report_chart_in))
            Legend(withdrawalColor, stringResource(R.string.report_chart_out))
        }
    }
}

@Composable
private fun description(report: CashFlowReport): String {
    val money = rememberMoneyFormatter()
    val signed = rememberSignedMoney()
    val months = report.period.monthCount
    return if (LocalAmountVisibility.current == AmountVisibility.HIDDEN) {
        stringResource(R.string.report_chart_description_hidden, months)
    } else {
        stringResource(
            R.string.report_chart_description,
            months,
            money(report.deposits),
            money(report.withdrawals),
            signed(report.net),
        )
    }
}

@Composable
private fun Legend(
    color: Color,
    label: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AhaSpace.xs)) {
        Box(Modifier.size(AhaSize.iconSm / 2).background(color, RoundedCornerShape(AhaRadius.xs)))
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

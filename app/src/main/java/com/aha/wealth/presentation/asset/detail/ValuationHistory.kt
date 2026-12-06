package com.aha.wealth.presentation.asset.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AmountVisibility
import com.aha.wealth.core.designsystem.LocalAmountVisibility
import com.aha.wealth.core.designsystem.MoneyText
import com.aha.wealth.core.designsystem.rememberMoneyFormatter
import com.aha.wealth.domain.asset.AssetDetail
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.presentation.asset.AssetFormat
import com.aha.wealth.presentation.asset.labelRes

@Composable
internal fun ValuationHistory(
    detail: AssetDetail,
    onOpenValuation: (valuationId: String) -> Unit,
) {
    val showQuantity = detail.asset.valuationMethod == ValuationMethod.QUANTITY_PRICE
    val chart = ValuationChartModel.of(detail.valuations, detail.asset.valuationMethod)
    val unit = detail.asset.unit?.let { stringResource(it.labelRes) }
    SectionCard(
        title = stringResource(R.string.asset_detail_history),
        trailing =
            chart?.let {
                if (unit != null && showQuantity) {
                    stringResource(R.string.valuation_chart_label_unit, unit)
                } else {
                    stringResource(R.string.valuation_chart_label_value)
                }
            },
    ) {
        chart?.let {
            ValuationChart(it, chartDescription(it, if (showQuantity) unit else null))
            Spacer(Modifier.height(AhaSpace.md))
        }
        detail.valuations.forEach { valuation ->
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ValuationRow(valuation, showQuantity) { onOpenValuation(valuation.id) }
        }
    }
}

@Composable
private fun ValuationRow(
    valuation: Valuation,
    showQuantity: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = AhaSize.touchTarget)
                .clickable(onClick = onClick)
                .padding(vertical = AhaSpace.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AhaSpace.md),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AhaSpace.xxs)) {
            Text(text = AssetFormat.date(valuation.valuationDate), style = MaterialTheme.typography.titleSmall)
            Text(
                text = stringResource(valuation.source.labelRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(AhaSpace.xxs)) {
            val money = rememberMoneyFormatter()
            MoneyText(amount = valuation.value, style = MaterialTheme.typography.titleSmall)
            val quantity = valuation.quantity
            val unitPrice = valuation.unitPrice
            if (showQuantity && quantity != null && unitPrice != null) {
                Text(
                    text =
                        stringResource(
                            R.string.asset_detail_history_quantity_price,
                            AssetFormat.quantity(quantity),
                            money(unitPrice),
                        ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * "Biểu đồ giá 1 {đơn vị} từ … đến …, từ … đến …", or "Biểu đồ giá trị …" when [unit] is null. While amounts are hidden
 * it names only the dates (F-009 H4).
 */
@Composable
private fun chartDescription(
    chart: ValuationChartModel,
    unit: String?,
): String {
    val first = AssetFormat.date(chart.firstDate)
    val last = AssetFormat.date(chart.lastDate)
    if (LocalAmountVisibility.current == AmountVisibility.HIDDEN) {
        return if (unit != null) {
            stringResource(R.string.valuation_chart_description_unit_hidden, unit, first, last)
        } else {
            stringResource(R.string.valuation_chart_description_value_hidden, first, last)
        }
    }
    val money = rememberMoneyFormatter()
    val from = money(chart.firstValue)
    val to = money(chart.lastValue)
    return if (unit != null) {
        stringResource(R.string.valuation_chart_description_unit, unit, first, last, from, to)
    } else {
        stringResource(R.string.valuation_chart_description_value, first, last, from, to)
    }
}

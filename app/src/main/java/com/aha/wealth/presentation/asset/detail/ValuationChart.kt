package com.aha.wealth.presentation.asset.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.LineChart
import com.aha.wealth.presentation.asset.AssetFormat

/**
 * The valuation line of S7: the shared [LineChart] with a dot on each valuation, and the first and last dates
 * underneath. Not interactive; [description] is what a screen reader says.
 */
@Composable
internal fun ValuationChart(
    model: ValuationChartModel,
    description: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.xs)) {
        LineChart(model.points, description, markEveryPoint = true, height = AhaSize.chartHeight)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            EndDate(AssetFormat.date(model.firstDate))
            EndDate(AssetFormat.date(model.lastDate))
        }
    }
}

@Composable
private fun EndDate(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

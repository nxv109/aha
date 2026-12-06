package com.aha.wealth.presentation.asset.detail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.presentation.asset.AssetFormat

private const val GRID_LINES = 3

/**
 * The valuation line of S7: three faint grid lines, a line through every valuation and a dot on each, with the first
 * and last dates underneath. Not interactive; [description] is what a screen reader says.
 */
@Composable
internal fun ValuationChart(
    model: ValuationChartModel,
    description: String,
) {
    val line = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outlineVariant
    val ring = MaterialTheme.colorScheme.surface
    Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.xs)) {
        Canvas(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(AhaSize.chartHeight)
                    .semantics { contentDescription = description },
        ) {
            val stroke = AhaSize.chartStroke.toPx()
            val dot = AhaSize.chartDot.toPx() / 2
            // Room for the ringed dots at the edges.
            val inset = dot + stroke
            val width = size.width - 2 * inset
            val height = size.height - 2 * inset
            repeat(GRID_LINES) { i ->
                val y = inset + height * i / (GRID_LINES - 1)
                drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = Stroke.HairlineWidth)
            }
            val offsets = model.points.map { Offset(inset + it.x * width, inset + (1 - it.y) * height) }
            val path = Path()
            offsets.forEachIndexed { i, o -> if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }
            drawPath(path, line, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            offsets.forEach {
                drawCircle(ring, radius = dot + stroke, center = it)
                drawCircle(line, radius = dot, center = it)
            }
        }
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

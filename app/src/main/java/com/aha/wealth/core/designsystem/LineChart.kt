package com.aha.wealth.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp

/** A point of a [LineChart], both in 0..1: [x] from left to right, [y] from bottom to top. */
data class ChartPoint(
    val x: Float,
    val y: Float,
)

private const val GRID_LINES = 3

/**
 * The line chart of S7 (F-006) and S0 (F-010): three faint grid lines, a line through [points] and a ringed dot on
 * each point, or only on the last one. Not interactive; [description] is what a screen reader says.
 */
@Composable
fun LineChart(
    points: List<ChartPoint>,
    description: String,
    markEveryPoint: Boolean,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val line = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outlineVariant
    val ring = MaterialTheme.colorScheme.surface
    Canvas(
        modifier =
            modifier
                .fillMaxWidth()
                .height(height)
                .semantics { contentDescription = description },
    ) {
        val stroke = AhaSize.chartStroke.toPx()
        val dot = AhaSize.chartDot.toPx() / 2
        // Room for the ringed dots at the edges.
        val inset = dot + stroke
        val width = size.width - 2 * inset
        val plotHeight = size.height - 2 * inset
        repeat(GRID_LINES) { i ->
            val y = inset + plotHeight * i / (GRID_LINES - 1)
            drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = Stroke.HairlineWidth)
        }
        val offsets = points.map { Offset(inset + it.x * width, inset + (1 - it.y) * plotHeight) }
        val path = Path()
        offsets.forEachIndexed { i, o -> if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }
        drawPath(path, line, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        val marked = if (markEveryPoint) offsets else listOfNotNull(offsets.lastOrNull())
        marked.forEach {
            drawCircle(ring, radius = dot + stroke, center = it)
            drawCircle(line, radius = dot, center = it)
        }
    }
}

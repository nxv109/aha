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

// The prototype tints the area under the trend line with the line colour at 8%.
private const val AREA_ALPHA = 0.08f

/**
 * The line chart of S7 (F-006) and S0 (F-010): three faint grid lines, a line through [points] and a ringed dot on
 * each point, or only on the last one. [fillArea] tints the area under the line (S0). Not interactive; [description]
 * is what a screen reader says.
 */
@Composable
fun LineChart(
    points: List<ChartPoint>,
    description: String,
    markEveryPoint: Boolean,
    height: Dp,
    modifier: Modifier = Modifier,
    fillArea: Boolean = false,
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
        if (fillArea && offsets.size > 1) {
            val bottom = inset + plotHeight
            val area =
                Path().apply {
                    addPath(path)
                    lineTo(offsets.last().x, bottom)
                    lineTo(offsets.first().x, bottom)
                    close()
                }
            drawPath(area, line.copy(alpha = AREA_ALPHA))
        }
        drawPath(path, line, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        val marked = if (markEveryPoint) offsets else listOfNotNull(offsets.lastOrNull())
        marked.forEach {
            drawCircle(ring, radius = dot + stroke, center = it)
            drawCircle(line, radius = dot, center = it)
        }
    }
}

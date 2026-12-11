package com.aha.wealth.presentation.goal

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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.domain.history.MonthlyPoint
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.format.DateTimeFormatter

private val labelFormatter = DateTimeFormatter.ofPattern("MM/yy")
private val HUNDRED = BigDecimal(100)

/** Each bar's height: what the goal held that month as a part of its target, capped at the target. */
object GoalHistoryBars {
    fun heights(
        points: List<MonthlyPoint>,
        target: BigDecimal,
    ): List<Float> =
        points.map {
            it.value
                .divide(target, 4, RoundingMode.HALF_UP)
                .min(BigDecimal.ONE)
                .toFloat()
        }

    fun percent(
        point: MonthlyPoint,
        target: BigDecimal,
    ): Int = (point.value * HUNDRED).divide(target, 0, RoundingMode.FLOOR).toInt()
}

/** "Lịch sử tiến độ": one `primary` bar per month, its share above it, a faint line at the target, "MM/yy" under. */
@Composable
internal fun GoalHistoryChart(
    points: List<MonthlyPoint>,
    target: BigDecimal,
) {
    val description =
        stringResource(
            R.string.goal_history_description,
            points.size,
            GoalHistoryBars.percent(points.first(), target),
            GoalHistoryBars.percent(points.last(), target),
        )
    val heights = GoalHistoryBars.heights(points, target)
    val barColor = MaterialTheme.colorScheme.primary
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AhaSpace.xs)) {
        // Above the bars, one to a column: the share of the target, which can pass 100% where the bar stops.
        Row(horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm)) {
            points.forEach {
                Text(
                    stringResource(R.string.goal_percent, GoalHistoryBars.percent(it, target)),
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Canvas(Modifier.fillMaxWidth().height(AhaSize.chartHeight).semantics { contentDescription = description }) {
            val gap = AhaSpace.sm.toPx()
            val barWidth = (size.width - gap * (points.size - 1)) / points.size
            drawLine(lineColor, Offset(0f, 0f), Offset(size.width, 0f), AhaSize.chartStroke.toPx() / 2)
            heights.forEachIndexed { index, height ->
                if (height <= 0f) return@forEachIndexed
                val barHeight = size.height * height
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(index * (barWidth + gap), size.height - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(AhaRadius.xs.toPx()),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm)) {
            points.forEach {
                Text(
                    it.month.format(labelFormatter),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

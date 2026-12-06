package com.aha.wealth.presentation.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace

/** One part of the bar: its share of the total (only here does money become a Float) and its group colour. */
internal data class BarSegment(
    val fraction: Float,
    val color: Color,
)

/**
 * The group tab's split bar: decoration only, so screen readers skip it; the list below is its legend. Parts sit apart
 * by [AhaSize.chartSegmentGap] on the card's surface, and a small part keeps at least [AhaSpace.xs].
 */
@Composable
internal fun AllocationBar(
    segments: List<BarSegment>,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxWidth()
                .height(AhaSpace.md)
                .clip(RoundedCornerShape(AhaRadius.full))
                .testTag(ALLOCATION_BAR_TAG)
                .clearAndSetSemantics {},
    ) {
        val gaps = AhaSize.chartSegmentGap * (segments.size - 1).coerceAtLeast(0)
        val usable = (maxWidth - gaps).value.coerceAtLeast(0f)
        val widths = segmentWidths(segments.map { it.fraction }, usable, AhaSpace.xs.value)
        Row(horizontalArrangement = Arrangement.spacedBy(AhaSize.chartSegmentGap)) {
            segments.forEachIndexed { index, segment ->
                Box(Modifier.width(widths[index].dp).fillMaxHeight().background(segment.color))
            }
        }
    }
}

/**
 * Splits [usable] by [fractions] so that no part is narrower than [min]: small parts take the minimum and the others
 * share what is left in proportion. When even the minimums do not fit, every part gets an equal width.
 */
internal fun segmentWidths(
    fractions: List<Float>,
    usable: Float,
    min: Float,
): List<Float> {
    if (fractions.isEmpty()) return emptyList()
    if (min * fractions.size >= usable) return List(fractions.size) { usable / fractions.size }
    val pinned = BooleanArray(fractions.size)
    while (true) {
        val free = usable - min * pinned.count { it }
        val freeShare = fractions.filterIndexed { i, _ -> !pinned[i] }.sum()
        val widths =
            fractions.mapIndexed { i, f ->
                if (pinned[i]) {
                    min
                } else if (freeShare >
                    0f
                ) {
                    free * f / freeShare
                } else {
                    0f
                }
            }
        val tooSmall = widths.indices.filter { !pinned[it] && widths[it] < min }
        if (tooSmall.isEmpty()) return widths
        tooSmall.forEach { pinned[it] = true }
    }
}

internal const val ALLOCATION_BAR_TAG = "allocation_bar"
